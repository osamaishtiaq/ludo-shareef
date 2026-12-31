package com.ludoshareef.core

import kotlin.random.Random
import kotlin.test.*

class SimulationTest {
    private val line = listOf(
        listOf(PlayerColor.RED, PlayerColor.YELLOW),
        listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW),
        PlayerColor.entries.toList(),
    )

    /** Every mix of the options gets its share of games. */
    private fun rulesFor(seed: Int) = RuleOption.entries.foldIndexed(Rules()) { i, rules, option ->
        option.set(rules, (seed / 6) shr i and 1 == 0)
    }

    private fun play(seed: Int, smart: Boolean, visit: (GameState, List<Event>) -> Unit): Int {
        val random = Random(seed)
        val session = GameSession(GameState.new(line[seed % 3].map { Seat(it, true) }, rulesFor(seed)), random)
        var steps = 0
        while (session.state.phase != Phase.OVER) {
            val events = when {
                session.state.phase == Phase.ROLL -> session.roll()
                smart -> session.move(session.botMove())
                else -> session.move(Engine.legalMoves(session.state).random(random))
            }
            visit(session.state, events)
            assertTrue(++steps < 20_000, "seed $seed did not finish")
        }
        return steps
    }

    @Test fun games_finish_and_never_break_an_invariant() {
        var sharedLandings = 0
        for (seed in 0 until 300) play(seed, smart = seed % 2 == 0) { s, events ->
            for (p in s.seats.indices) {
                if (!s.gateOpen(p)) {
                    val last = if (s.rules.lapWithoutKill) Track.PAST_GATE else Track.GATE
                    assertTrue(s.positions[p].all { it <= last }, "past the gate without a kill")
                }
            }
            // Nobody shares an ordinary square after a landing, unless two or more pieces were there before.
            for (moved in events.filterIsInstance<Event.Moved>()) {
                val end = moved.path.last()
                if (!Track.isOnTrack(end)) continue
                val square = Track.square(s.seats[moved.player].color, end)
                if (Track.isSafeSquare(square)) continue
                val owners = s.seats.indices.flatMap { p ->
                    s.positions[p].filter { Track.isOnTrack(it) && Track.square(s.seats[p].color, it) == square }.map { p }
                }
                if (owners.any { it != moved.player }) {
                    assertTrue(s.rules.stacksAreSafe && owners.size >= 3, "square $square is shared by $owners")
                    sharedLandings++
                }
            }
            if (s.phase == Phase.MOVE) assertTrue(Engine.legalMoves(s).isNotEmpty())
            assertEquals(s, GameCodec.decode(GameCodec.encode(s)))
            assertEquals(s.seats.size * 4, BoardGeometry.placements(s).size)
        }
        assertTrue(sharedLandings > 0, "no game landed on a jori, so the check above proved nothing")
    }

    @Test fun games_that_start_with_everyone_stuck_still_finish() {
        for (seed in 0 until 60) {
            val random = Random(seed)
            val seats = line[seed % 3].map { Seat(it, true) }
            val rules = Rules(lapWithoutKill = false, stacksAreSafe = seed % 2 == 0)
            val stuck = GameState.new(seats, rules).copy(
                positions = seats.indices.map { List(4) { Track.GATE } }, bank = emptyList(), isStalemate = true,
            )
            val session = GameSession(stuck, random)
            var steps = 0
            while (session.state.phase != Phase.OVER) {
                if (session.state.phase == Phase.ROLL) session.roll()
                else if (seed % 4 < 2) session.move(session.botMove())
                else session.move(Engine.legalMoves(session.state).random(random))
                assertTrue(++steps < 20_000, "seed $seed did not finish")
            }
        }
    }

    @Test fun bot_beats_random_play() {
        var wins = 0
        val games = 200
        for (seed in 0 until games) {
            val random = Random(seed)
            val botSeat = seed % 2
            val session = GameSession(GameState.new(line[0].map { Seat(it, true) }), random)
            while (session.state.phase != Phase.OVER) when {
                session.state.phase == Phase.ROLL -> session.roll()
                session.state.current == botSeat -> session.move(session.botMove())
                else -> session.move(Engine.legalMoves(session.state).random(random))
            }
            if (session.state.ranking.first() == botSeat) wins++
        }
        assertTrue(wins > games * 7 / 10, "bot won only $wins of $games")
    }

    @Test fun broken_saves_are_rejected() {
        val good = GameCodec.encode(GameState.new(line[0].map { Seat(it, false) }))
        assertNotNull(GameCodec.decode(good))
        for (bad in listOf("", "hello", good.replaceFirst("2|", "3|"), good.dropLast(6), good.replace("-1", "99"))) {
            assertNull(GameCodec.decode(bad), bad)
        }
    }

    @Test fun saves_from_before_the_new_options_still_open() {
        val old = assertNotNull(GameCodec.decode("1|10|00,21|5,2,-1,-1/31,32,-1,-1|0,0|0|MOVE|3,5|0|0|"))
        assertEquals(Rules(bonusRollOnHome = false), old.rules)
        assertEquals(listOf(3, 5), old.bank)
        assertEquals(old, GameCodec.decode(GameCodec.encode(old)))
    }

    @Test fun saves_from_before_the_kill_option_still_need_a_kill() {
        val save = assertNotNull(GameCodec.decode("2|1101|00,21|5,2,-1,-1/31,32,-1,-1|0,0|0|MOVE|3,5|0|0||0"))
        assertEquals(Rules(lapWithoutKill = false), save.rules)
    }

    @Test fun forced_move_only_when_there_is_no_choice() {
        val base = GameState.new(line[0].map { Seat(it, false) }).copy(phase = Phase.MOVE)
        assertNotNull(GameSession(base.copy(bank = listOf(6))).forcedMove()) // four pieces, all in the yard
        val two = base.copy(positions = listOf(listOf(3, 9, -1, -1), base.positions[1]))
        assertNull(GameSession(two.copy(bank = listOf(2))).forcedMove())
        assertNull(GameSession(GameState.new(base.seats)).forcedMove())
    }
}
