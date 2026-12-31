package com.ludoshareef.core

/** The rules in docs/rules.md, as pure functions. The caller supplies dice values. */
object Engine {

    fun roll(state: GameState, value: Int): Step {
        check(state.phase == Phase.ROLL) { "Cannot roll now" }
        require(value in 1..6) { "A die shows 1 to 6" }
        val player = state.current
        val events = mutableListOf<Event>(Event.Rolled(player, value))
        val sixes = if (value == 6) state.sixesInARow + 1 else 0

        if (sixes == 3) { // R-ROLL-3
            events += Event.TurnBurned(player)
            return Step(nextTurn(state, events), events)
        }
        val rolled = state.copy(bank = state.bank + value, sixesInARow = sixes)
        if (value == 6) { // R-ROLL-1
            events += Event.RollAgain(player)
            return Step(rolled, events)
        }
        return Step(settle(rolled, events), events)
    }

    /** Moves the current player may make, one per piece and distinct banked number. Empty while rolling. */
    fun legalMoves(state: GameState): List<Move> =
        if (state.phase != Phase.MOVE) emptyList() else usableMoves(state)

    /** Where [move] would end, or null if it is not allowed. */
    fun destination(state: GameState, move: Move): Int? = pathOf(state, move)?.last()

    fun move(state: GameState, move: Move): Step {
        check(state.phase == Phase.MOVE) { "Cannot move now" }
        require(move.die in state.bank) { "${move.die} is not in the bank" }
        val path = requireNotNull(pathOf(state, move)) { "Illegal move $move" }
        val player = state.current
        val target = path.last()
        val events = mutableListOf<Event>(Event.Moved(player, move.token, path))

        val positions = state.positions.map { it.toMutableList() }
        positions[player][move.token] = target
        var captures = state.captures
        var bonus = state.bonusRolls
        var ranking = state.ranking

        val victims = capturedBy(state, target)
        for (victim in victims) { // R-KILL-1
            events += Event.Captured(player, victim.player, victim.token, positions[victim.player][victim.token])
            positions[victim.player][victim.token] = Track.YARD
            if (captures[player] == 0 && state.rules.killToEnterHome) events += Event.GateOpened(player) // R-KILL-5
            captures = captures.mapIndexed { i, n -> if (i == player) n + 1 else n }
        }
        if (victims.isNotEmpty() && state.rules.bonusRollOnCapture) bonus++ // R-BONUS-1

        if (target == Track.HOME) {
            events += Event.ReachedHome(player, move.token)
            if (positions[player].all { it == Track.HOME }) { // R-END-1
                ranking = ranking + player
                events += Event.PlayerFinished(player, ranking.size)
            } else if (state.rules.bonusRollOnHome) {
                bonus++ // R-BONUS-2
            }
        }

        val moved = state.copy(
            positions = positions,
            captures = captures,
            bank = state.bank - move.die, // removes one occurrence
            bonusRolls = bonus,
            ranking = ranking,
            isStalemate = state.isStalemate && victims.isEmpty(),
        )
        return Step(settle(moved, events), events)
    }

    /** Decides what the current player does next, once rolling has stopped or a number has been spent. */
    private fun settle(state: GameState, events: MutableList<Event>): GameState {
        val player = state.current
        if (player in state.ranking) {
            val left = state.seats.indices.filter { it !in state.ranking }
            if (left.size > 1) return nextTurn(state, events)
            events += Event.GameOver // R-END-2
            return state.copy(phase = Phase.OVER, bank = emptyList(), bonusRolls = 0, ranking = state.ranking + left)
        }
        if (state.bonusRolls > 0) { // R-BONUS-1: at once, keeping the numbers not yet spent
            events += Event.BonusRoll(player)
            return state.copy(phase = Phase.ROLL, sixesInARow = 0, bonusRolls = state.bonusRolls - 1)
        }
        if (usableMoves(state).isNotEmpty()) return state.copy(phase = Phase.MOVE)
        if (state.bank.isNotEmpty()) events += Event.NumbersLost(player, state.bank) // R-ROLL-4
        return nextTurn(state, events)
    }

    /** All four pieces wait at a closed gate, and may not go round again. */
    private fun isStuck(state: GameState, player: Int): Boolean =
        !state.rules.lapWithoutKill && !state.gateOpen(player) && state.positions[player].all { it == Track.GATE }

    private fun nextTurn(state: GameState, events: MutableList<Event>): GameState {
        var next = state.current
        do next = (next + 1) % state.seats.size while (next in state.ranking)
        events += Event.TurnStarted(next)
        val started = state.copy(
            current = next,
            phase = Phase.ROLL,
            bank = emptyList(),
            sixesInARow = 0,
            bonusRolls = 0,
        )
        return if (isStuck(started, next)) sendOneBack(started, events) else started
    }

    /** R-MOVE-5: nothing happens until everyone is stuck; then each stuck player gives up one piece's lap. */
    private fun sendOneBack(state: GameState, events: MutableList<Event>): GameState {
        val inPlay = state.seats.indices.filter { it !in state.ranking }
        if (!state.isStalemate && !inPlay.all { isStuck(state, it) }) return state
        val token = TOKENS_PER_PLAYER - 1
        events += Event.SentBack(state.current, token)
        return state.copy(
            isStalemate = true,
            positions = state.positions.mapIndexed { player, tokens ->
                if (player == state.current) tokens.toMutableList().also { it[token] = Track.YARD } else tokens
            },
        )
    }

    private fun usableMoves(state: GameState): List<Move> =
        state.bank.distinct().flatMap { die ->
            (0 until TOKENS_PER_PLAYER).map { Move(it, die) }.filter { pathOf(state, it) != null }
        }

    private fun pathOf(state: GameState, move: Move): List<Int>? {
        val player = state.current
        return Track.path(state.positions[player][move.token], move.die, state.gateOpen(player), state.rules.lapWithoutKill)
    }

    /** Opposing pieces the current player captures by landing on [target]. */
    private fun capturedBy(state: GameState, target: Int): List<Piece> {
        if (!Track.isOnTrack(target)) return emptyList()
        val square = Track.square(state.seats[state.current].color, target)
        if (Track.isSafeSquare(square)) return emptyList() // R-KILL-4
        val there = state.positions.flatMapIndexed { player, tokens ->
            tokens.indices
                .filter { Track.isOnTrack(tokens[it]) && Track.square(state.seats[player].color, tokens[it]) == square }
                .map { Piece(player, it) }
        }
        if (state.rules.stacksAreSafe && there.size >= 2) return emptyList() // R-KILL-2
        return there.filter { it.player != state.current }
    }

    private data class Piece(val player: Int, val token: Int)
}
