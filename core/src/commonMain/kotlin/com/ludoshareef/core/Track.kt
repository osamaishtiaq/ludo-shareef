package com.ludoshareef.core

/**
 * Positions are relative to the piece's owner:
 * `-1` yard, `0..51` track, `52..56` home column, `57` home.
 *
 * [GATE] is the last square before the home column. [PAST_GATE] is only reached on an extra lap.
 */
object Track {
    const val YARD = -1
    const val START = 0
    const val GATE = 50
    const val PAST_GATE = 51
    const val LENGTH = 52
    const val COLUMN_FIRST = 52
    const val COLUMN_LAST = 56
    const val HOME = 57

    private const val SECTOR = 13
    private const val STAR_OFFSET = 8

    fun isOnTrack(position: Int): Boolean = position in START..PAST_GATE
    fun isInColumn(position: Int): Boolean = position in COLUMN_FIRST..COLUMN_LAST

    /** Shared square number, `0..51`, counted clockwise from red's start square. */
    fun square(color: PlayerColor, position: Int): Int {
        require(isOnTrack(position)) { "Position $position is not on the shared track" }
        return (position + color.ordinal * SECTOR) % LENGTH
    }

    /** R-BOARD-3 */
    fun isSafeSquare(square: Int): Boolean = square % SECTOR == 0 || square % SECTOR == STAR_OFFSET

    /**
     * Every position a piece passes through when it spends [die], or null if it cannot use that number.
     * Other pieces are not considered here. [lap] says whether a piece may go round again at a closed gate.
     */
    fun path(from: Int, die: Int, gateOpen: Boolean, lap: Boolean = true): List<Int>? {
        if (from == HOME) return null
        if (from == YARD) return if (die == 6) listOf(START) else null // R-MOVE-1
        val path = ArrayList<Int>(die)
        var at = from
        repeat(die) {
            at = when {
                at == HOME -> return null // R-MOVE-2
                at == GATE && gateOpen -> COLUMN_FIRST // R-MOVE-3
                at == GATE && !lap -> return null // R-MOVE-4, off
                at == PAST_GATE -> START // R-MOVE-4
                else -> at + 1
            }
            path += at
        }
        return path
    }
}
