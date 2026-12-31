package com.ludoshareef.core

/** A rule players can switch. [on] and [off] say what each choice means, for the settings page. */
enum class RuleOption(
    val title: String,
    val on: String,
    val off: String,
    private val read: (Rules) -> Boolean,
    private val write: (Rules, Boolean) -> Rules,
) {
    KILL_TO_ENTER(
        "Kill needed to go home",
        "You must kill at least one piece before any of yours can enter the home column.",
        "Your pieces can enter the home column as soon as they get there.",
        { it.killToEnterHome }, { rules, value -> rules.copy(killToEnterHome = value) },
    ),
    LAP(
        "Another lap without a kill",
        "A piece that reaches its home column before you have a kill goes round the board again.",
        "It waits on the last square before the column until you make a kill. Numbers that would take it further can't be used on it.",
        { it.lapWithoutKill }, { rules, value -> rules.copy(lapWithoutKill = value) },
    ),
    SAFE_STACKS(
        "Stacked pieces are safe",
        "Two or more pieces on one square are all safe, whatever their colours. Anyone can land there, but nobody is killed.",
        "Stacking gives no protection. Landing on a square kills every opponent's piece there.",
        { it.stacksAreSafe }, { rules, value -> rules.copy(stacksAreSafe = value) },
    ),
    KILL_BONUS(
        "Bonus roll for a kill",
        "A kill gives you another roll, right away.",
        "A kill sends the piece back, and nothing more.",
        { it.bonusRollOnCapture }, { rules, value -> rules.copy(bonusRollOnCapture = value) },
    ),
    HOME_BONUS(
        "Bonus roll for reaching home",
        "Every piece you bring home gives you another roll, right away.",
        "Bringing a piece home gives no extra roll.",
        { it.bonusRollOnHome }, { rules, value -> rules.copy(bonusRollOnHome = value) },
    );

    /** The option this one depends on: while that is off, this one changes nothing. */
    val needs: RuleOption? get() = if (this == LAP) KILL_TO_ENTER else null

    fun isOn(rules: Rules): Boolean = read(rules)
    fun set(rules: Rules, on: Boolean): Rules = write(rules, on)
}

data class RuleText(val title: String, val body: String)

/** "How to play", written for the rules in use. Both clients show exactly this. */
object RuleBook {
    fun describe(rules: Rules): List<RuleText> = listOf(
        RuleText("Getting out", "Only a six brings a piece out of the yard."),
        RuleText(
            "Roll first, then move",
            "A six gives another roll. When you finish rolling, spend the numbers in any order on any pieces.",
        ),
        RuleText("Three sixes burn", "Three sixes in a row and you lose every number you have not used."),
        if (!rules.killToEnterHome) RuleText(
            "No kill needed", "Your pieces can enter the home column as soon as they get there.",
        )
        else RuleText(
            "No kill, no home",
            "Kill at least one piece before any of yours can enter the home column. " +
                if (rules.lapWithoutKill) "Until then your pieces keep going round."
                else "Until then your pieces wait on the last square before it. " +
                    "If nobody can move any more, each stuck player sends one piece back to the yard on their turn.",
        ),
        if (rules.stacksAreSafe) RuleText(
            "Stacked pieces are safe",
            "Two or more pieces on one square are all safe, even in different colours. Anyone can land there and join " +
                "them. Once only one piece is left, it can be killed again.",
        )
        else RuleText("Stacks are not safe", "Landing on a square kills every opponent's piece there, stacked or not."),
        RuleText("Stars are safe", "Nobody is killed on a star or a start square."),
        RuleText("Bonus rolls", bonus(rules)),
        RuleText("Getting home", "A piece needs the exact number to reach home. First to bring all four home wins."),
    )

    private fun bonus(rules: Rules): String {
        val reasons = listOfNotNull(
            "kill a piece".takeIf { rules.bonusRollOnCapture },
            "bring a piece home".takeIf { rules.bonusRollOnHome },
        )
        if (reasons.isEmpty()) return "Only a six gives another roll."
        return "Roll again right away when you ${reasons.joinToString(" or ")}. Numbers you have not used are kept."
    }
}
