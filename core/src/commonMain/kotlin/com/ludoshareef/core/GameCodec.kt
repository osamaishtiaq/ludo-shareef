package com.ludoshareef.core

/** Saves a game as one line of text. */
object GameCodec {
    private const val VERSION = "2"

    /** Saves from before there were options for laps and stacks, or stalemates. */
    private const val OLD_VERSION = "1"

    fun encode(state: GameState): String = listOf(
        VERSION,
        with(state.rules) { listOf(bonusRollOnCapture, bonusRollOnHome, lapWithoutKill, stacksAreSafe, killToEnterHome) }
            .joinToString("") { flag(it) },
        state.seats.joinToString(",") { "${it.color.ordinal}${flag(it.isBot)}" },
        state.positions.joinToString("/") { numbers(it) },
        numbers(state.captures),
        state.current.toString(),
        state.phase.name,
        numbers(state.bank),
        state.sixesInARow.toString(),
        state.bonusRolls.toString(),
        numbers(state.ranking),
        flag(state.isStalemate),
    ).joinToString("|")

    /** Null when [text] is not a save this version can read. */
    fun decode(text: String): GameState? = try {
        parse(text)
    } catch (_: RuntimeException) {
        null
    }

    private fun parse(text: String): GameState? {
        val f = text.split("|")
        val isOld = f[0] == OLD_VERSION && f.size == 11
        if (!isOld && (f[0] != VERSION || f.size != 12)) return null
        val seats = f[2].split(",").map { Seat(PlayerColor.entries[it[0].digitToInt()], it[1] == '1') }
        val state = GameState(
            rules = Rules(
                bonusRollOnCapture = f[1][0] == '1',
                bonusRollOnHome = f[1][1] == '1',
                lapWithoutKill = isOld || f[1][2] == '1',
                stacksAreSafe = isOld || f[1][3] == '1',
                killToEnterHome = f[1].getOrNull(4) != '0', // missing from saves made before this option
            ),
            seats = seats,
            positions = f[3].split("/").map(::list),
            captures = list(f[4]),
            current = f[5].toInt(),
            phase = Phase.valueOf(f[6]),
            bank = list(f[7]),
            sixesInARow = f[8].toInt(),
            bonusRolls = f[9].toInt(),
            ranking = list(f[10]),
            isStalemate = !isOld && f[11] == "1",
        )
        return state.takeIf(::isConsistent)
    }

    private fun isConsistent(s: GameState): Boolean =
        s.seats.size in 2..4 &&
            s.seats.distinctBy { it.color }.size == s.seats.size &&
            s.positions.size == s.seats.size &&
            s.positions.all { p -> p.size == TOKENS_PER_PLAYER && p.all { it in Track.YARD..Track.HOME } } &&
            s.captures.size == s.seats.size &&
            s.captures.all { it >= 0 } &&
            s.current in s.seats.indices &&
            s.bank.all { it in 1..6 } &&
            s.sixesInARow in 0..2 &&
            s.bonusRolls >= 0 &&
            s.ranking.all { it in s.seats.indices } &&
            s.ranking.distinct().size == s.ranking.size &&
            (s.phase == Phase.OVER || s.current !in s.ranking) &&
            (s.phase != Phase.MOVE || Engine.legalMoves(s).isNotEmpty())

    private fun flag(on: Boolean) = if (on) "1" else "0"
    private fun numbers(values: List<Int>) = values.joinToString(",")
    private fun list(text: String) = if (text.isEmpty()) emptyList() else text.split(",").map { it.toInt() }
}
