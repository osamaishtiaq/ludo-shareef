package com.ludoshareef.app

import com.ludoshareef.core.Event
import com.ludoshareef.core.PlayerColor

/**
 * Everything the game says while playing. Kept together so it can be translated in one place;
 * the rules are worded in core, in RuleBook.
 * Sentences are for screen readers; [short] is what appears on the board.
 */
class Texts(private val names: List<String>) {
    private fun isYou(player: Int) = names[player] == YOU
    private fun whose(player: Int) = if (isYou(player)) "Your" else "${names[player]}'s"

    fun roll(player: Int) = "${whose(player)} turn. Roll the dice"
    fun playing(player: Int) = "${names[player]} is playing"
    fun pick(numbers: Int, die: Int) = if (numbers > 1) "Pick a number, then a piece" else "Pick a piece to move $die"

    /** A word or two to flash on the board, or null when the picture says enough. */
    fun short(event: Event): String? = when (event) {
        is Event.TurnBurned -> "3 sixes: burned!"
        is Event.Captured -> "Captured!"
        is Event.GateOpened -> "Gate open"
        is Event.SentBack -> "Stuck: one goes back"
        is Event.ReachedHome -> "Home!"
        is Event.NumbersLost -> "No move"
        is Event.BonusRoll -> "+1 roll"
        is Event.PlayerFinished -> listOf("1st!", "2nd!", "3rd!").getOrNull(event.place - 1)
        else -> null
    }

    /** What to announce for [event], or null when the animation says enough. */
    fun of(event: Event): String? = when (event) {
        is Event.TurnBurned -> "Three sixes! ${whose(event.player)} turn is burned"
        is Event.Captured -> {
            val victim = if (isYou(event.player)) "your piece" else names[event.player]
            "${names[event.by]} captured $victim!"
        }
        is Event.GateOpened -> "${whose(event.player)} gate is open"
        is Event.SentBack -> "Everyone is stuck. One of ${if (isYou(event.player)) "your" else "${names[event.player]}'s"} pieces goes back to the yard"
        is Event.ReachedHome -> "${whose(event.player)} piece is home"
        is Event.NumbersLost -> "No move for ${event.values.joinToString(" and ")}"
        is Event.BonusRoll -> "Bonus roll for ${if (isYou(event.player)) "you" else names[event.player]}"
        is Event.PlayerFinished -> "${names[event.player]} finished in place ${event.place}"
        else -> null
    }

    companion object {
        const val YOU = "You"
        const val ROLL_AGAIN = "Six! Roll again"

        fun color(color: PlayerColor) = color.name.lowercase().replaceFirstChar { it.uppercase() }
    }
}
