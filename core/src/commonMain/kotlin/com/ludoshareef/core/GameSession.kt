package com.ludoshareef.core

import kotlin.random.Random

/** One game in progress. Holds the state and supplies the dice; both clients drive the game through this. */
class GameSession(state: GameState, private val random: Random = Random.Default) {
    var state: GameState = state
        private set

    val isBotTurn: Boolean get() = state.phase != Phase.OVER && state.seats[state.current].isBot

    fun roll(): List<Event> = apply(Engine.roll(state, random.nextInt(1, 7)))

    fun move(move: Move): List<Event> = apply(Engine.move(state, move))

    /**
     * The move to play without asking, when every legal move spends the same number on pieces standing
     * together. Null when the player has a real choice.
     */
    fun forcedMove(): Move? {
        val moves = Engine.legalMoves(state)
        val choices = moves.distinctBy { it.die to state.positions[state.current][it.token] }
        return moves.firstOrNull().takeIf { choices.size == 1 }
    }

    /** Moves to offer for [die]. Pieces piled on one square are the same choice, so only the top one is offered. */
    fun choices(die: Int): List<Move> {
        val positions = state.positions[state.current]
        val moves = Engine.legalMoves(state).filter { it.die == die }
        return moves.filter { move ->
            positions[move.token] == Track.YARD ||
                moves.none { it.token > move.token && positions[it.token] == positions[move.token] }
        }
    }

    fun botMove(): Move = Bot.choose(state)

    fun save(): String = GameCodec.encode(state)

    private fun apply(step: Step): List<Event> {
        state = step.state
        return step.events
    }

    companion object {
        fun restore(save: String): GameSession? = GameCodec.decode(save)?.let { GameSession(it) }
    }
}
