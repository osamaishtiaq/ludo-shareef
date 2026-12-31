package com.ludoshareef.core

const val TOKENS_PER_PLAYER = 4

/** Clockwise from the top left of the board. The order fixes where each colour starts. */
enum class PlayerColor { RED, GREEN, YELLOW, BLUE }

/** Options that differ between tables. See docs/rules.md. */
data class Rules(
    val bonusRollOnCapture: Boolean = true,
    val bonusRollOnHome: Boolean = true,
    /** When off, pieces enter their home column without a kill, and [lapWithoutKill] means nothing. */
    val killToEnterHome: Boolean = true,
    /** When off, pieces wait at the gate until their player has a kill. */
    val lapWithoutKill: Boolean = true,
    /** When off, stacked pieces can be captured. */
    val stacksAreSafe: Boolean = true,
)

data class Seat(val color: PlayerColor, val isBot: Boolean)

enum class Phase { ROLL, MOVE, OVER }

/**
 * Everything about a game at one moment.
 *
 * Players are indexes into [seats]. [positions] holds each player's four pieces, using the numbering in [Track].
 */
data class GameState(
    val rules: Rules,
    val seats: List<Seat>,
    val positions: List<List<Int>>,
    val captures: List<Int>,
    val current: Int,
    val phase: Phase,
    /** Numbers rolled this turn and not yet spent. */
    val bank: List<Int>,
    val sixesInARow: Int,
    /** Bonus rolls earned and not yet taken. */
    val bonusRolls: Int,
    /** Players who have finished, best first. */
    val ranking: List<Int>,
    /** True from the moment every player is stuck at a closed gate until the next capture, see R-MOVE-5. */
    val isStalemate: Boolean = false,
) {
    fun gateOpen(player: Int): Boolean = !rules.killToEnterHome || captures[player] > 0

    companion object {
        fun new(seats: List<Seat>, rules: Rules = Rules(), first: Int = 0): GameState {
            require(seats.size in 2..4) { "Ludo needs 2 to 4 players" }
            require(seats.map { it.color }.distinct().size == seats.size) { "Each player needs their own colour" }
            require(first in seats.indices)
            return GameState(
                rules = rules,
                seats = seats.toList(),
                positions = seats.map { List(TOKENS_PER_PLAYER) { Track.YARD } },
                captures = seats.map { 0 },
                current = first,
                phase = Phase.ROLL,
                bank = emptyList(),
                sixesInARow = 0,
                bonusRolls = 0,
                ranking = emptyList(),
            )
        }
    }
}

/** Spend the banked number [die] on the current player's piece [token]. */
data class Move(val token: Int, val die: Int)

/** What happened, in order. Clients animate these and never work it out from the state. */
sealed interface Event {
    data class Rolled(val player: Int, val value: Int) : Event
    data class RollAgain(val player: Int) : Event
    data class TurnBurned(val player: Int) : Event

    /** [path] is every position passed through, ending at the destination. */
    data class Moved(val player: Int, val token: Int, val path: List<Int>) : Event
    data class Captured(val by: Int, val player: Int, val token: Int, val from: Int) : Event
    data class GateOpened(val player: Int) : Event
    /** Everyone was stuck, so this piece went from the gate back to its yard. */
    data class SentBack(val player: Int, val token: Int) : Event
    data class ReachedHome(val player: Int, val token: Int) : Event
    data class BonusRoll(val player: Int) : Event

    /** Banked numbers that no piece could use. */
    data class NumbersLost(val player: Int, val values: List<Int>) : Event
    data class PlayerFinished(val player: Int, val place: Int) : Event
    data class TurnStarted(val player: Int) : Event
    data object GameOver : Event
}

data class Step(val state: GameState, val events: List<Event>)
