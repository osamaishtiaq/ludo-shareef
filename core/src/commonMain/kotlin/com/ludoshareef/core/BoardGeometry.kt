package com.ludoshareef.core

/** A point on the 15 × 15 board, in squares, from the top left. */
data class BoardPoint(val x: Double, val y: Double)

/**
 * Where to draw one piece. [scale] is 1 when it has the square to itself. [count] is the size of the pile for
 * the piece on top of one, and 1 for every other piece.
 */
data class Placement(
    val player: Int,
    val token: Int,
    val x: Double,
    val y: Double,
    val scale: Double,
    val count: Int,
)

/** Maps positions to places on the board. The artwork in `art/build.mjs` uses the same grid. */
object BoardGeometry {
    const val SIZE = 15

    /** Column and row of each shared square, clockwise from red's start square. */
    val trackCells: List<Pair<Int, Int>> = buildList {
        for (x in 1..5) add(x to 6)
        for (y in 5 downTo 0) add(6 to y)
        add(7 to 0)
        for (y in 0..5) add(8 to y)
        for (x in 9..14) add(x to 6)
        add(14 to 7)
        for (x in 14 downTo 9) add(x to 8)
        for (y in 9..14) add(8 to y)
        add(7 to 14)
        for (y in 14 downTo 9) add(6 to y)
        for (x in 5 downTo 0) add(x to 8)
        add(0 to 7)
        add(0 to 6)
    }

    private val yardCentres = listOf(3.0 to 3.0, 12.0 to 3.0, 12.0 to 12.0, 3.0 to 12.0)
    private val yardOffsets = listOf(-1.0 to -1.0, 1.0 to -1.0, 1.0 to 1.0, -1.0 to 1.0)

    /** Unit vector from each colour's edge of the board towards the centre. */
    private val inward = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)

    /** Centre of a square for one of [color]'s pieces, with the board turned clockwise by [turns] quarters. */
    fun point(color: PlayerColor, token: Int, position: Int, turns: Int = 0): BoardPoint {
        var point = unturned(color, token, position)
        repeat(turns) { point = BoardPoint(SIZE - point.y, point.x) }
        return point
    }

    private fun unturned(color: PlayerColor, token: Int, position: Int): BoardPoint {
        val (dx, dy) = inward[color.ordinal]
        return when {
            position == Track.YARD -> {
                val (cx, cy) = yardCentres[color.ordinal]
                val (ox, oy) = yardOffsets[token]
                BoardPoint(cx + ox * YARD_SPREAD, cy + oy * YARD_SPREAD)
            }
            Track.isOnTrack(position) -> {
                val (x, y) = trackCells[Track.square(color, position)]
                BoardPoint(x + 0.5, y + 0.5)
            }
            else -> {
                // The column runs from 6 squares out to 2 squares out; home rests in the colour's triangle.
                val out = if (position == Track.HOME) 0.95 else 6.0 - (position - Track.COLUMN_FIRST)
                BoardPoint(7.5 - dx * out, 7.5 - dy * out)
            }
        }
    }

    /** Size of a piece that has its place to itself. Yards have room to spare, so pieces there are bigger. */
    fun restScale(position: Int): Double = when (position) {
        Track.YARD -> 1.3
        Track.HOME -> 0.8
        else -> 1.0
    }

    /**
     * Every piece, lowest first. A colour's pieces on one square are fanned out like flat counters; colours
     * sharing a square lie side by side. Offsets are applied after turning the board, so piles always fan the same way.
     */
    fun placements(state: GameState, turns: Int = 0): List<Placement> {
        val pieces = state.positions.flatMapIndexed { player, tokens ->
            tokens.mapIndexed { token, position ->
                Piece(player, token, position, point(state.seats[player].color, token, position, turns))
            }
        }
        return pieces.groupBy { it.at }.values.flatMap { square ->
            val piles = square.groupBy { it.player }.values.toList()
            piles.flatMapIndexed { i, pile ->
                val (dx, dy) = spread(piles.size)[i]
                val scale = restScale(pile.first().position) * shrink(piles.size)
                pile.mapIndexed { level, piece ->
                    val shift = (level - (pile.size - 1) / 2.0) * PILE_STEP * scale
                    val count = if (level == pile.lastIndex) pile.size else 1
                    Placement(piece.player, piece.token, piece.at.x + dx + shift, piece.at.y + dy - shift, scale, count)
                }
            }
        }.sortedWith(compareBy({ it.player }, { it.token }))
    }

    /** Safe squares with a piece on them, which hides the star. Clients show that the square is safe around the piece. */
    fun coveredStars(state: GameState, turns: Int = 0): List<BoardPoint> =
        state.positions.flatMapIndexed { player, tokens ->
            val color = state.seats[player].color
            tokens.filter { Track.isOnTrack(it) && Track.isSafeSquare(Track.square(color, it)) }
                .map { point(color, 0, it, turns) }
        }.distinct()

    /** Index of the point nearest a tap at ([x], [y]), or null when none is within [REACH] squares. */
    fun nearest(x: Double, y: Double, points: List<BoardPoint>): Int? {
        fun distance(p: BoardPoint) = (p.x - x) * (p.x - x) + (p.y - y) * (p.y - y)
        return points.indices.minByOrNull { distance(points[it]) }?.takeIf { distance(points[it]) <= REACH * REACH }
    }

    private data class Piece(val player: Int, val token: Int, val position: Int, val at: BoardPoint)

    private const val YARD_SPREAD = 0.95
    private const val PILE_STEP = 0.13
    private const val REACH = 1.5

    private fun shrink(piles: Int): Double = when (piles) {
        1 -> 1.0
        2 -> 0.6
        else -> 0.5
    }

    private fun spread(piles: Int): List<Pair<Double, Double>> = when (piles) {
        1 -> listOf(0.0 to 0.0)
        2 -> listOf(-0.32 to 0.0, 0.32 to 0.0)
        else -> listOf(-0.28 to -0.28, 0.28 to -0.28, 0.28 to 0.28, -0.28 to 0.28)
    }
}
