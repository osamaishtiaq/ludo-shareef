package com.ludoshareef.core

data class Area(val x: Double, val y: Double, val width: Double, val height: Double) {
    val right: Double get() = x + width
    val bottom: Double get() = y + height
}

/** A fold that divides the screen, measured from the top left of the usable area. */
data class Fold(val isHorizontal: Boolean, val start: Double, val end: Double)

/** [stations] are in corner order, see [Seating]. [isSplit] means a fold separates the board from the stations. */
data class Arrangement(val board: Area, val stations: List<Area>, val menu: Area, val isSplit: Boolean)

/** How a station arranges its parts, in the direction its player reads it. */
enum class StationShape { BLOCK, ROW, COLUMN }

/**
 * [perLine] is how many dice go side by side before the next line starts. [identity] is how much to enlarge the
 * player's piece, medal and score.
 */
data class StationLayout(val shape: StationShape, val die: Double, val perLine: Int, val identity: Double)

/** One die to show from the bank. [count] is above 1 when it stands for several equal numbers. */
data class BankDie(val value: Int, val count: Int)

/** Every number as its own die, as on a table, until there are too many; then equal numbers share one. */
fun bankDice(bank: List<Int>): List<BankDie> =
    if (bank.size <= 3) bank.map { BankDie(it, 1) }
    else bank.groupingBy { it }.eachCount().map { BankDie(it.key, it.value) }

/**
 * Sizes the game screen, in dp or CSS pixels. The board gets nearly the whole short side; the stations share the
 * strips left over on the long side, each next to its own yard.
 */
object TableLayout {
    const val MENU = 44.0

    /** Room for a player's piece, medal and score inside a station. */
    const val IDENTITY_WIDTH = 64.0
    const val IDENTITY_HEIGHT = 52.0
    private const val EDGE = 4.0
    private const val STRIP = 72.0
    private const val USUAL_DICE = 3
    private const val BIGGEST_DIE = 84.0

    fun arrange(width: Double, height: Double, fold: Fold? = null): Arrangement =
        fold?.let { split(width, height, it) } ?: around(width, height)

    private fun around(width: Double, height: Double): Arrangement {
        val short = minOf(width, height)
        val long = maxOf(width, height)
        val size = maxOf(minOf(short - 2 * EDGE, long - 2 * STRIP), 160.0)
        val board = Area((width - size) / 2, (height - size) / 2, size, size)
        val depth = minOf((long - size) / 2 - EDGE, maxOf(200.0, size * 0.32))
        val length = short / 2 - MENU / 2 - EDGE // the menu sits between the two stations of a strip
        return if (width > height) {
            val left = board.x - EDGE - depth
            val right = board.right + EDGE
            val low = height - length
            Arrangement(
                board,
                listOf(
                    Area(left, 0.0, depth, length), Area(right, 0.0, depth, length),
                    Area(right, low, depth, length), Area(left, low, depth, length),
                ),
                Area(EDGE, (height - MENU) / 2, MENU, MENU),
                isSplit = false,
            )
        } else {
            val top = board.y - EDGE - depth
            val low = board.bottom + EDGE
            val right = width - length
            Arrangement(
                board,
                listOf(
                    Area(0.0, top, length, depth), Area(right, top, length, depth),
                    Area(right, low, length, depth), Area(0.0, low, length, depth),
                ),
                Area((width - MENU) / 2, EDGE, MENU, MENU),
                isSplit = false,
            )
        }
    }

    /** Board on one side of the fold, everything else on the other. Null when a side would be too small. */
    private fun split(width: Double, height: Double, fold: Fold): Arrangement? {
        val first = if (fold.isHorizontal) Area(0.0, 0.0, width, fold.start) else Area(0.0, 0.0, fold.start, height)
        val second =
            if (fold.isHorizontal) Area(0.0, fold.end, width, height - fold.end)
            else Area(fold.end, 0.0, width - fold.end, height)
        if (minOf(first.width, first.height) < 200 || minOf(second.width, second.height) < 220) return null
        val size = minOf(first.width, first.height) - 2 * EDGE
        val top = second.y + MENU + 2 * EDGE
        val w = second.width / 2
        val h = (second.bottom - top) / 2
        return Arrangement(
            Area((first.width - size) / 2, (first.height - size) / 2, size, size),
            listOf(
                Area(second.x, top, w, h), Area(second.x + w, top, w, h),
                Area(second.x + w, top + h, w, h), Area(second.x, top + h, w, h),
            ),
            Area(second.right - EDGE - MENU, second.y + EDGE, MENU, MENU),
            isSplit = true,
        )
    }

    /**
     * Fits [dice] dice into a station of this size, as its player sees it. The shape is chosen for a usual full
     * bank, so it does not change while dice come and go.
     */
    fun station(width: Double, height: Double, dice: Int): StationLayout {
        val shape = StationShape.entries.maxBy { fit(it, width, height, USUAL_DICE, 1.0).first }
        val identity = identityScale(shape, width - EDGE, height - EDGE)
        val (die, perLine) = fit(shape, width, height, maxOf(dice, 1), identity)
        return StationLayout(shape, die.coerceIn(24.0, BIGGEST_DIE), perLine, identity)
    }

    /** Uses the room the dice leave. Does not depend on how many dice there are, so nothing jumps during a turn. */
    private fun identityScale(shape: StationShape, w: Double, h: Double): Double {
        fun diceRoom(across: Double) = USUAL_DICE * (minOf(across, BIGGEST_DIE) + EDGE)
        val scale = when (shape) {
            StationShape.BLOCK -> minOf(w / IDENTITY_WIDTH, (h - BIGGEST_DIE - EDGE) / IDENTITY_HEIGHT)
            StationShape.ROW -> minOf(h / IDENTITY_HEIGHT, (w - diceRoom(h)) / IDENTITY_WIDTH)
            StationShape.COLUMN -> minOf(w / IDENTITY_WIDTH, (h - diceRoom(w)) / IDENTITY_HEIGHT)
        }
        return scale.coerceIn(1.0, 1.8)
    }

    /** The biggest die that fits, and how many go on a line. */
    private fun fit(shape: StationShape, width: Double, height: Double, dice: Int, identity: Double): Pair<Double, Int> {
        val w = width - EDGE
        val h = height - EDGE
        val roomWide = if (shape == StationShape.ROW) w - IDENTITY_WIDTH * identity - EDGE else w
        val roomHigh = if (shape == StationShape.ROW) h else h - IDENTITY_HEIGHT * identity - EDGE
        fun size(perLine: Int): Double {
            val lines = (dice + perLine - 1) / perLine
            return minOf((roomWide - EDGE * (perLine - 1)) / perLine, (roomHigh - EDGE * (lines - 1)) / lines)
        }
        val perLine = when (shape) {
            StationShape.ROW -> dice
            StationShape.COLUMN -> 1
            StationShape.BLOCK -> if (dice <= USUAL_DICE) dice else (1..dice).maxBy(::size)
        }
        return size(perLine) to perLine
    }
}
