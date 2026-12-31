package com.ludoshareef.core

/** A point on the 15 × 15 board, in squares, from the top left. */
data class BoardPoint(val x: Double, val y: Double)

/** Where to draw one piece. [scale] is 1 when it has the square to itself. */
data class Placement(val player: Int, val token: Int, val x: Double, val y: Double, val scale: Double)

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

    fun point(color: PlayerColor, token: Int, position: Int): BoardPoint {
        val (dx, dy) = inward[color.ordinal]
        return when {
            position == Track.YARD -> {
                val (cx, cy) = yardCentres[color.ordinal]
                val (ox, oy) = yardOffsets[token]
                BoardPoint(cx + ox, cy + oy)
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

    /** Every piece, with pieces that share a square spread out so that all of them can be seen and picked. */
    fun placements(state: GameState): List<Placement> {
        val pieces = state.positions.flatMapIndexed { player, tokens ->
            tokens.mapIndexed { token, position ->
                Triple(player, token, point(state.seats[player].color, token, position))
            }
        }
        return pieces.groupBy { it.third }.values.flatMap { group ->
            val spots = spread(group.size)
            group.mapIndexed { i, (player, token, centre) ->
                Placement(player, token, centre.x + spots[i].first, centre.y + spots[i].second, scaleFor(group.size))
            }
        }.sortedWith(compareBy({ it.player }, { it.token }))
    }

    private fun scaleFor(count: Int): Double = when {
        count == 1 -> 1.0
        count == 2 -> 0.74
        count <= 4 -> 0.54
        else -> 0.4
    }

    private fun spread(count: Int): List<Pair<Double, Double>> = when {
        count == 1 -> listOf(0.0 to 0.0)
        count == 2 -> listOf(-0.2 to -0.1, 0.2 to 0.1)
        count <= 4 -> listOf(-0.22 to -0.22, 0.22 to -0.22, 0.22 to 0.22, -0.22 to 0.22)
        else -> {
            val perRow = if (count <= 9) 3 else 4
            val gap = 0.9 / perRow
            List(count) { i ->
                ((i % perRow) - (perRow - 1) / 2.0) * gap to ((i / perRow) - (perRow - 1) / 2.0) * gap
            }
        }
    }
}
