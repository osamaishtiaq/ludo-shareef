package com.ludoshareef.core

import com.ludoshareef.core.PlayerColor.*
import kotlin.test.*

class SeatingTest {
    private fun seats(vararg people: PlayerColor) = PlayerColor.entries.map { Seat(it, it !in people) }
    private val yard = List(4) { Track.YARD }

    @Test fun the_first_person_sits_bottom_right_and_upright() {
        for (color in PlayerColor.entries) {
            val turns = Seating.turns(seats(color))
            assertEquals(2, Seating.corner(color, turns))
            val yardPoint = BoardGeometry.point(color, 0, Track.YARD, turns)
            assertTrue(yardPoint.x > 9 && yardPoint.y > 9, "$color yard is at $yardPoint")
        }
        assertEquals(0, Seating.facing(2))
    }

    @Test fun players_face_the_four_sides_in_turn_order() {
        val turns = Seating.turns(seats(RED, GREEN, YELLOW, BLUE))
        // Bottom, left, top, right: clockwise round the table, like the turns.
        assertEquals(listOf(0, 90, 180, 270), PlayerColor.entries.map { Seating.facing(Seating.corner(it, turns)) })
    }

    @Test fun turning_the_board_moves_every_square_with_it() {
        for (position in Track.START..Track.HOME) {
            assertEquals(
                BoardGeometry.point(GREEN, 0, position),
                BoardGeometry.point(RED, 0, position, turns = 1),
                "position $position",
            )
        }
    }

    @Test fun one_colour_piles_up_and_two_colours_stand_side_by_side() {
        val state = GameState.new(listOf(Seat(RED, false), Seat(YELLOW, false)))
            .copy(positions = listOf(listOf(5, 5, -1, -1), listOf(31, -1, -1, -1)))
        val (first, second) = BoardGeometry.placements(state).take(2)
        // Fanned towards the top right, where the count is shown.
        assertTrue(second.x > first.x && second.y < first.y)
        assertEquals(listOf(1, 2), listOf(first.count, second.count))
        val visitor = BoardGeometry.placements(state)[4]
        assertTrue(visitor.x > first.x && visitor.scale < 1.0)
        // The colours lie next to each other, not on top of each other.
        assertTrue(visitor.x - second.x >= visitor.scale * 0.9)
    }

    @Test fun covered_stars_are_reported_once_each() {
        // Red has two pieces on its star and one on an ordinary square; yellow shares red's star and is on its start.
        val state = GameState.new(listOf(Seat(RED, false), Seat(YELLOW, false)))
            .copy(positions = listOf(listOf(8, 8, 3, 53), listOf(34, 0, -1, -1)))
        assertEquals(
            setOf(BoardGeometry.point(RED, 0, 8), BoardGeometry.point(YELLOW, 0, 0)),
            BoardGeometry.coveredStars(state).toSet(),
        )
        assertEquals(2, BoardGeometry.coveredStars(state).size)
    }

    @Test fun a_tap_picks_the_nearest_piece_within_reach() {
        val points = listOf(BoardPoint(2.5, 6.5), BoardPoint(4.5, 6.5))
        assertEquals(0, BoardGeometry.nearest(3.2, 7.3, points))
        assertEquals(1, BoardGeometry.nearest(3.8, 6.0, points))
        assertNull(BoardGeometry.nearest(9.0, 9.0, points))
        assertNull(BoardGeometry.nearest(1.0, 1.0, emptyList()))
    }

    @Test fun a_pile_is_offered_once_but_every_yard_piece_is() {
        val state = GameState.new(listOf(Seat(RED, false), Seat(YELLOW, true)))
            .copy(positions = listOf(listOf(5, 5, -1, -1), yard), bank = listOf(6), phase = Phase.MOVE)
        assertEquals(listOf(1, 2, 3), GameSession(state).choices(6).map { it.token })
    }
}
