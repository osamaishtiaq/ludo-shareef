package com.ludoshareef.core

/**
 * Who sits where. Corners are numbered clockwise: 0 top left, 1 top right, 2 bottom right, 3 bottom left.
 * People sit one to a side, as around a paper board.
 */
object Seating {
    const val CORNERS = 4
    private const val FIRST_PERSON = 2

    /** Quarter turns clockwise that put the first person at the bottom right. */
    fun turns(seats: List<Seat>): Int {
        val person = seats.firstOrNull { !it.isBot } ?: return 0
        return (FIRST_PERSON - person.color.ordinal + CORNERS) % CORNERS
    }

    fun corner(color: PlayerColor, turns: Int): Int = (color.ordinal + turns) % CORNERS

    /** Clockwise rotation, in degrees, that makes something readable from the side this corner's player sits on. */
    fun facing(corner: Int): Int = when (corner) {
        0 -> 180 // top
        1 -> 270 // right
        2 -> 0 // bottom
        else -> 90 // left
    }
}
