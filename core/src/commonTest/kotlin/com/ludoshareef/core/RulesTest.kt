package com.ludoshareef.core

import com.ludoshareef.core.PlayerColor.*
import kotlin.test.*

/** One test or more per rule in docs/rules.md, named after its ID. */
class RulesTest {
    private val yard = List(4) { Track.YARD }

    /** Red (player 0) against yellow (player 1), who starts 26 squares further on. */
    private fun game(
        red: List<Int> = yard,
        yellow: List<Int> = yard,
        bank: List<Int> = emptyList(),
        captures: List<Int> = listOf(0, 0),
        rules: Rules = Rules(),
    ) = GameState.new(listOf(Seat(RED, false), Seat(YELLOW, false)), rules).copy(
        positions = listOf(red, yellow),
        captures = captures,
        bank = bank,
        phase = if (bank.isEmpty()) Phase.ROLL else Phase.MOVE,
    )

    private fun GameState.rollAll(vararg values: Int) =
        values.fold(Step(this, emptyList())) { step, v -> Engine.roll(step.state, v) }

    /** Yellow's position for the square red calls [red]. */
    private fun yellowAt(red: Int) = (red + 26) % 52

    @Test fun R_BOARD_1_players_and_pieces() {
        assertFails { GameState.new(listOf(Seat(RED, false))) }
        assertFails { GameState.new(listOf(Seat(RED, false), Seat(RED, false))) }
        assertTrue(GameState.new(PlayerColor.entries.map { Seat(it, false) }).positions.all { it == yard })
    }

    @Test fun R_BOARD_2_lap_column_home() {
        assertEquals(52, BoardGeometry.trackCells.toSet().size)
        // 50 steps to the gate, 5 column squares, then home.
        assertEquals(listOf(50, 52, 53, 54, 55, 56), Track.path(49, 6, gateOpen = true))
        assertEquals(Track.HOME, Track.path(56, 1, gateOpen = true)!!.last())
        // Neighbouring squares touch, including where the lap closes.
        val cells = BoardGeometry.trackCells
        for (i in cells.indices) {
            val (a, b) = cells[i] to cells[(i + 1) % 52]
            val dx = kotlin.math.abs(a.first - b.first)
            val dy = kotlin.math.abs(a.second - b.second)
            assertTrue(maxOf(dx, dy) == 1, "squares $i and next do not touch")
        }
    }

    @Test fun R_BOARD_3_safe_squares() {
        assertEquals(listOf(0, 8, 13, 21, 26, 34, 39, 47), (0..51).filter(Track::isSafeSquare))
    }

    @Test fun R_ROLL_1_six_rolls_again_and_nothing_moves_until_rolling_ends() {
        val once = Engine.roll(game(), 6)
        assertEquals(Phase.ROLL, once.state.phase)
        assertEquals(0, once.state.current)
        assertTrue(Engine.legalMoves(once.state).isEmpty())
        assertFails { Engine.move(once.state, Move(0, 6)) }
        val done = Engine.roll(once.state, 4).state
        assertEquals(Phase.MOVE, done.phase)
        assertEquals(listOf(6, 4), done.bank)
    }

    @Test fun R_ROLL_2_numbers_spent_in_any_order_on_any_piece() {
        val s = game(red = listOf(2, 10, -1, -1)).rollAll(6, 3).state
        assertEquals(
            setOf(Move(0, 6), Move(1, 6), Move(2, 6), Move(3, 6), Move(0, 3), Move(1, 3)),
            Engine.legalMoves(s).toSet(),
        )
        val afterThree = Engine.move(s, Move(1, 3)).state
        assertEquals(listOf(6), afterThree.bank)
        val afterSix = Engine.move(afterThree, Move(1, 6)).state
        assertEquals(listOf(2, 19, -1, -1), afterSix.positions[0])
        assertEquals(1, afterSix.current)
    }

    @Test fun R_ROLL_2_spending_one_of_two_equal_numbers_keeps_the_other() {
        val s = Engine.move(game(red = listOf(2, -1, -1, -1), bank = listOf(6, 6, 1)), Move(0, 6)).state
        assertEquals(listOf(6, 1), s.bank)
    }

    @Test fun R_ROLL_3_three_sixes_burn_the_turn() {
        val step = game(red = listOf(5, -1, -1, -1)).rollAll(6, 6, 6)
        assertTrue(Event.TurnBurned(0) in step.events)
        assertEquals(1, step.state.current)
        assertEquals(emptyList(), step.state.bank)
        assertEquals(listOf(5, -1, -1, -1), step.state.positions[0])
    }

    @Test fun R_ROLL_4_unusable_numbers_are_lost() {
        val none = Engine.roll(game(), 5)
        assertTrue(Event.NumbersLost(0, listOf(5)) in none.events)
        assertEquals(1, none.state.current)
        // The six opens a piece, which can then use the five.
        val s = Engine.move(game().rollAll(6, 5).state, Move(0, 6)).state
        assertEquals(listOf(Move(0, 5)), Engine.legalMoves(s))
    }

    @Test fun R_MOVE_1_only_a_six_leaves_the_yard() {
        for (die in 1..5) assertNull(Track.path(Track.YARD, die, gateOpen = false))
        assertEquals(listOf(Track.START), Track.path(Track.YARD, 6, gateOpen = false))
    }

    @Test fun R_MOVE_2_home_needs_the_exact_number() {
        val s = game(red = listOf(54, -1, -1, -1), captures = listOf(1, 0))
        assertEquals(1, Engine.roll(s, 4).state.current)
        assertEquals(Phase.MOVE, Engine.roll(s, 3).state.phase)
        assertEquals(1, Engine.roll(s, 5).state.current)
    }

    @Test fun R_MOVE_3_and_4_no_kill_means_another_lap() {
        assertEquals(listOf(50, 51, 0, 1), Track.path(49, 4, gateOpen = false))
        assertEquals(listOf(50, 52, 53, 54), Track.path(49, 4, gateOpen = true))
        // A piece already past the gate when the kill comes has to go round again.
        assertEquals(listOf(0, 1), Track.path(51, 2, gateOpen = true))
    }

    @Test fun R_KILL_1_and_5_capture_sends_home_and_opens_the_gate() {
        val s = game(red = listOf(2, 48, -1, -1), yellow = listOf(yellowAt(5), 0, -1, -1), bank = listOf(3, 4))
        val step = Engine.move(s, Move(0, 3))
        assertEquals(listOf(-1, 0, -1, -1), step.state.positions[1])
        assertTrue(Event.GateOpened(0) in step.events)
        assertTrue(step.state.gateOpen(0))
        assertFalse(step.state.gateOpen(1))
        // The other piece benefits at once: 48 + 4 now turns into the column.
        assertEquals(53, Engine.destination(step.state, Move(1, 4)))
    }

    @Test fun R_KILL_1_every_lone_colour_on_the_square_is_captured() {
        // Green starts 13 squares after red, yellow 26. Red lands on square 5, where each has one piece.
        val s = GameState.new(listOf(RED, GREEN, YELLOW).map { Seat(it, false) }).copy(
            positions = listOf(listOf(2, -1, -1, -1), listOf(44, -1, -1, -1), listOf(yellowAt(5), -1, -1, -1)),
            bank = listOf(3), phase = Phase.MOVE,
        )
        val step = Engine.move(s, Move(0, 3))
        assertEquals(listOf(yard, yard), step.state.positions.drop(1))
        assertEquals(2, step.state.captures[0])
        // Two bonus rolls (R-BONUS-1): one is being taken now, one is still owed.
        assertEquals(Phase.ROLL, step.state.phase)
        assertEquals(0, step.state.current)
        assertEquals(1, step.state.bonusRolls)
    }

    @Test fun R_KILL_2_landing_on_a_jori_shares_the_square_without_a_kill() {
        val s = game(red = listOf(2, -1, -1, -1), yellow = listOf(yellowAt(5), yellowAt(5), -1, -1), bank = listOf(3))
        val step = Engine.move(s, Move(0, 3))
        assertEquals(5, step.state.positions[0][0])
        assertEquals(s.positions[1], step.state.positions[1])
        assertTrue(step.events.none { it is Event.Captured })
        assertFalse(step.state.gateOpen(0))
        assertEquals(1, step.state.current) // no kill, so no bonus roll
    }

    @Test fun R_KILL_6_a_broken_jori_is_captured_only_by_the_next_piece_to_land() {
        // Red already shares square 5 with a yellow jori. Yellow moves one of the two away.
        val shared = game(red = listOf(5, 2, -1, -1), yellow = listOf(yellowAt(5), yellowAt(5), -1, -1))
            .copy(current = 1, bank = listOf(1), phase = Phase.MOVE)
        val broken = Engine.move(shared, Move(1, 1))
        assertTrue(broken.events.none { it is Event.Captured })
        assertEquals(yellowAt(5), broken.state.positions[1][0])
        assertEquals(5, broken.state.positions[0][0])
        // Red's second piece lands there and captures the one left behind.
        val kill = Engine.move(Engine.roll(broken.state, 3).state, Move(1, 3))
        assertEquals(Track.YARD, kill.state.positions[1][0])
        assertEquals(yellowAt(6), kill.state.positions[1][1])
        assertEquals(listOf(5, 5, -1, -1), kill.state.positions[0])
        assertTrue(kill.state.gateOpen(0))
    }

    @Test fun R_KILL_7_a_jori_does_not_protect_a_visitor() {
        // A third yellow piece lands on its own jori's square, where red has one piece.
        val s = game(red = listOf(5, -1, -1, -1), yellow = listOf(yellowAt(5), yellowAt(5), yellowAt(3), -1))
            .copy(current = 1, bank = listOf(2), phase = Phase.MOVE)
        val step = Engine.move(s, Move(2, 2))
        assertEquals(yard, step.state.positions[0])
        assertTrue(step.state.gateOpen(1))
    }

    @Test fun R_KILL_2_a_player_can_stack_their_own_pieces() {
        val s = Engine.move(game(red = listOf(2, 5, -1, -1), bank = listOf(3)), Move(0, 3)).state
        assertEquals(listOf(5, 5, -1, -1), s.positions[0])
    }

    @Test fun R_KILL_3_a_jori_can_be_passed() {
        val s = game(red = listOf(2, -1, -1, -1), yellow = listOf(yellowAt(5), yellowAt(5), -1, -1), bank = listOf(4))
        assertEquals(6, Engine.move(s, Move(0, 4)).state.positions[0][0])
    }

    @Test fun R_KILL_4_safe_squares_are_shared() {
        val s = game(red = listOf(5, -1, -1, -1), yellow = listOf(yellowAt(8), yellowAt(8), -1, -1), bank = listOf(3))
        val step = Engine.move(s, Move(0, 3))
        assertEquals(8, step.state.positions[0][0])
        assertEquals(yellowAt(8), step.state.positions[1][0])
        assertTrue(step.events.none { it is Event.Captured })
        // Coming out onto a start square an opponent is standing on.
        val out = Engine.move(game(yellow = listOf(yellowAt(0), -1, -1, -1), bank = listOf(6)), Move(0, 6))
        assertTrue(out.events.none { it is Event.Captured })
    }

    @Test fun R_BONUS_1_capture_earns_a_roll_after_the_bank_is_spent() {
        val s = game(red = listOf(2, -1, -1, -1), yellow = listOf(yellowAt(5), -1, -1, -1), bank = listOf(3, 1))
        val first = Engine.move(s, Move(0, 3)).state
        assertEquals(Phase.MOVE, first.phase)
        val second = Engine.move(first, Move(0, 1))
        assertTrue(Event.BonusRoll(0) in second.events)
        assertEquals(0, second.state.current)
        assertEquals(Phase.ROLL, second.state.phase)
        assertEquals(0, second.state.sixesInARow)
        assertEquals(0, second.state.bonusRolls)

        val off = Engine.move(s.copy(rules = Rules(bonusRollOnCapture = false), bank = listOf(3)), Move(0, 3))
        assertEquals(1, off.state.current)
    }

    @Test fun R_BONUS_2_reaching_home_earns_a_roll() {
        val s = game(red = listOf(55, 3, -1, -1), captures = listOf(1, 0), bank = listOf(2))
        assertEquals(0, Engine.move(s, Move(0, 2)).state.current)
        assertEquals(1, Engine.move(s.copy(rules = Rules(bonusRollOnHome = false)), Move(0, 2)).state.current)
    }

    @Test fun R_END_1_and_2_places_and_game_over() {
        val three = GameState.new(listOf(RED, GREEN, YELLOW).map { Seat(it, false) }).copy(
            positions = listOf(listOf(57, 57, 57, 56), listOf(57, 57, 57, 56), yard),
            captures = listOf(1, 1, 0),
        )
        val first = Engine.move(Engine.roll(three, 1).state, Move(3, 1))
        assertTrue(Event.PlayerFinished(0, 1) in first.events)
        assertEquals(1, first.state.current)
        // Green misses, yellow misses, and finished red is skipped.
        val backToGreen = first.state.rollAll(2, 2).state
        assertEquals(1, backToGreen.current)
        val end = Engine.move(Engine.roll(backToGreen, 1).state, Move(3, 1))
        assertEquals(Event.GameOver, end.events.last())
        assertEquals(Phase.OVER, end.state.phase)
        assertEquals(listOf(0, 1, 2), end.state.ranking)
    }
}
