package com.ludoshareef.core

import kotlin.random.Random
import kotlin.test.*

class SimulationTest {
    private val line = listOf(
        listOf(PlayerColor.RED, PlayerColor.YELLOW),
        listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW),
        PlayerColor.entries.toList(),
    )

    private fun play(seed: Int, smart: Boolean, visit: (GameState, List<Event>) -> Unit): Int {
        val random = Random(seed)
        val session = GameSession(GameState.new(line[seed % 3].map { Seat(it, true) }), random)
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
                if (!s.gateOpen(p)) assertTrue(s.positions[p].all { it <= Track.PAST_GATE }, "past the gate without a kill")
            }
            // After a landing on an ordinary square, every opposing colour there has a jori.
            for (moved in events.filterIsInstance<Event.Moved>()) {
                val end = moved.path.last()
                if (!Track.isOnTrack(end)) continue
                val square = Track.square(s.seats[moved.player].color, end)
                if (Track.isSafeSquare(square)) continue
                for (p in s.seats.indices) if (p != moved.player) {
                    val there = s.positions[p].count { Track.isOnTrack(it) && Track.square(s.seats[p].color, it) == square }
                    assertTrue(there != 1, "a lone piece survived a landing on $square")
                    if (there > 1) sharedLandings++
                }
            }
            if (s.phase == Phase.MOVE) assertTrue(Engine.legalMoves(s).isNotEmpty())
            assertEquals(s, GameCodec.decode(GameCodec.encode(s)))
            assertEquals(s.seats.size * 4, BoardGeometry.placements(s).size)
        }
        assertTrue(sharedLandings > 0, "no game landed on a jori, so the check above proved nothing")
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
        for (bad in listOf("", "hello", good.replaceFirst("1|", "2|"), good.dropLast(4), good.replace("-1", "99"))) {
            assertNull(GameCodec.decode(bad), bad)
        }
    }

    @Test fun forced_move_only_when_there_is_no_choice() {
        val base = GameState.new(line[0].map { Seat(it, false) }).copy(phase = Phase.MOVE)
        assertNotNull(GameSession(base.copy(bank = listOf(6))).forcedMove()) // four pieces, all in the yard
        val two = base.copy(positions = listOf(listOf(3, 9, -1, -1), base.positions[1]))
        assertNull(GameSession(two.copy(bank = listOf(2))).forcedMove())
        assertNull(GameSession(GameState.new(base.seats)).forcedMove())
    }
}
