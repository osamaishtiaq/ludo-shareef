package com.ludoshareef.core

/** A computer player: scores each legal move one step ahead and takes the best. */
object Bot {
    fun choose(state: GameState): Move =
        Engine.legalMoves(state).maxByOrNull { score(state, it) } ?: error("No legal move to choose from")

    private fun score(state: GameState, move: Move): Int {
        val me = state.current
        val from = state.positions[me][move.token]
        val to = checkNotNull(Engine.destination(state, move))
        val step = Engine.move(state, move)
        val after = step.state

        var score = if (from == Track.YARD) 45 else move.die
        for (event in step.events) if (event is Event.Captured) {
            score += 100 + event.from
            if (!state.gateOpen(me)) score += 120 // the first kill opens the gate
        }
        if (to == Track.HOME) score += 90
        else if (Track.isInColumn(to) && !Track.isInColumn(from)) score += 60

        // Waiting at a closed gate wins nothing; stay behind the others, where a kill is possible.
        if (to == Track.GATE && !after.gateOpen(me) && !state.rules.lapWithoutKill) score -= 20

        // Judge danger from the position itself, whoever's turn comes next.
        score += (danger(state, me, move.token) - danger(after, me, move.token)) / 2
        for (token in 0 until TOKENS_PER_PLAYER) {
            if (token != move.token) score += (danger(state, me, token) - danger(after, me, token)) / 2
        }
        return score
    }

    /** How much would be lost if this piece were captured, scaled by how many opponents are within reach behind it. */
    private fun danger(state: GameState, player: Int, token: Int): Int {
        val position = state.positions[player][token]
        if (!Track.isOnTrack(position)) return 0
        val square = Track.square(state.seats[player].color, position)
        val company = state.positions.withIndex().sumOf { (other, tokens) ->
            tokens.count { Track.isOnTrack(it) && Track.square(state.seats[other].color, it) == square }
        }
        val stacked = state.rules.stacksAreSafe && company > 1
        if (Track.isSafeSquare(square) || stacked) return 0
        val hunters = state.positions.withIndex().sumOf { (other, tokens) ->
            if (other == player) 0
            else tokens.count { at ->
                Track.isOnTrack(at) && (1..6).any { die ->
                    val end = Track.path(at, die, state.gateOpen(other), state.rules.lapWithoutKill)?.last()
                    end != null && Track.isOnTrack(end) && Track.square(state.seats[other].color, end) == square
                }
            }
        }
        return minOf(hunters, 3) * (15 + position)
    }
}
