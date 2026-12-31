@file:OptIn(kotlin.js.ExperimentalJsExport::class)

package com.ludoshareef.core

/**
 * The engine as the web client sees it. Everything returned is a plain JavaScript object or array;
 * the shapes are documented in web/js/types.js.
 */
@JsExport
class LudoGame internal constructor(private val session: GameSession) {

    fun state(): dynamic {
        val s = session.state
        val out = js("({})")
        out.seats = s.seats.map { seat ->
            val o = js("({})")
            o.color = seat.color.name.lowercase()
            o.isBot = seat.isBot
            o
        }.toTypedArray()
        out.positions = s.positions.map { it.toTypedArray() }.toTypedArray()
        out.captures = s.captures.toTypedArray()
        out.current = s.current
        out.phase = s.phase.name
        out.bank = s.bank.toTypedArray()
        out.bonusRolls = s.bonusRolls
        out.ranking = s.ranking.toTypedArray()
        out.isBotTurn = session.isBotTurn
        return out
    }

    fun placements(): Array<dynamic> = BoardGeometry.placements(session.state).map { p ->
        val o = js("({})")
        o.player = p.player
        o.token = p.token
        o.x = p.x
        o.y = p.y
        o.scale = p.scale
        o
    }.toTypedArray()

    /** Board point for one of [player]'s pieces, in squares. */
    fun point(player: Int, token: Int, position: Int): dynamic {
        val p = BoardGeometry.point(session.state.seats[player].color, token, position)
        val o = js("({})")
        o.x = p.x
        o.y = p.y
        return o
    }

    fun legalMoves(): Array<dynamic> = Engine.legalMoves(session.state).map(::moveObject).toTypedArray()
    fun forcedMove(): dynamic = session.forcedMove()?.let(::moveObject)
    fun botMove(): dynamic = moveObject(session.botMove())
    fun roll(): Array<dynamic> = session.roll().map(::eventObject).toTypedArray()
    fun move(token: Int, die: Int): Array<dynamic> = session.move(Move(token, die)).map(::eventObject).toTypedArray()
    fun save(): String = session.save()

    private fun moveObject(move: Move): dynamic {
        val o = js("({})")
        o.token = move.token
        o.die = move.die
        o.to = Engine.destination(session.state, move)
        return o
    }

    private fun eventObject(event: Event): dynamic {
        val o = js("({})")
        when (event) {
            is Event.Rolled -> { o.type = "rolled"; o.player = event.player; o.value = event.value }
            is Event.RollAgain -> { o.type = "rollAgain"; o.player = event.player }
            is Event.TurnBurned -> { o.type = "turnBurned"; o.player = event.player }
            is Event.Moved -> {
                o.type = "moved"; o.player = event.player; o.token = event.token; o.path = event.path.toTypedArray()
            }
            is Event.Captured -> {
                o.type = "captured"; o.by = event.by; o.player = event.player; o.token = event.token; o.from = event.from
            }
            is Event.GateOpened -> { o.type = "gateOpened"; o.player = event.player }
            is Event.ReachedHome -> { o.type = "reachedHome"; o.player = event.player; o.token = event.token }
            is Event.BonusRoll -> { o.type = "bonusRoll"; o.player = event.player }
            is Event.NumbersLost -> {
                o.type = "numbersLost"; o.player = event.player; o.values = event.values.toTypedArray()
            }
            is Event.PlayerFinished -> { o.type = "playerFinished"; o.player = event.player; o.place = event.place }
            is Event.TurnStarted -> { o.type = "turnStarted"; o.player = event.player }
            Event.GameOver -> o.type = "gameOver"
        }
        return o
    }
}

/** [colors] are lower-case colour names in clockwise order; [bots] says which of them the computer plays. */
@JsExport
fun newGame(
    colors: Array<String>,
    bots: Array<Boolean>,
    bonusRollOnCapture: Boolean,
    bonusRollOnHome: Boolean,
): LudoGame {
    val seats = colors.mapIndexed { i, name -> Seat(PlayerColor.valueOf(name.uppercase()), bots[i]) }
    return LudoGame(GameSession(GameState.new(seats, Rules(bonusRollOnCapture, bonusRollOnHome))))
}

/** Null when the save cannot be read. */
@JsExport
fun restoreGame(save: String): LudoGame? = GameSession.restore(save)?.let(::LudoGame)
