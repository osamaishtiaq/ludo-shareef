@file:OptIn(kotlin.js.ExperimentalJsExport::class)

package com.ludoshareef.core

/**
 * The engine as the web client sees it. Everything returned is a plain JavaScript object or array;
 * the shapes are documented in web/js/types.js.
 */
@JsExport
class LudoGame internal constructor(private val session: GameSession) {
    private val turns = Seating.turns(session.state.seats)

    fun state(): dynamic {
        val s = session.state
        val out = js("({})")
        out.seats = s.seats.map { seat ->
            val o = js("({})")
            o.color = seat.color.name.lowercase()
            o.isBot = seat.isBot
            o.corner = Seating.corner(seat.color, turns)
            o
        }.toTypedArray()
        out.positions = s.positions.map { it.toTypedArray() }.toTypedArray()
        out.captures = s.captures.toTypedArray()
        out.current = s.current
        out.phase = s.phase.name
        out.bank = s.bank.toTypedArray()
        out.bonusRolls = s.bonusRolls
        out.sixesInARow = s.sixesInARow
        out.killToEnterHome = s.rules.killToEnterHome
        out.gatesOpen = s.seats.indices.map(s::gateOpen).toTypedArray()
        out.ranking = s.ranking.toTypedArray()
        out.isBotTurn = session.isBotTurn
        out.turns = turns
        return out
    }

    fun placements(): Array<dynamic> = BoardGeometry.placements(session.state, turns).map { p ->
        val o = js("({})")
        o.player = p.player
        o.token = p.token
        o.x = p.x
        o.y = p.y
        o.scale = p.scale
        o.count = p.count
        o
    }.toTypedArray()

    /** Points of the safe squares that have a piece on them. */
    fun coveredStars(): Array<dynamic> = BoardGeometry.coveredStars(session.state, turns).map {
        val o = js("({})")
        o.x = it.x
        o.y = it.y
        o
    }.toTypedArray()

    /** Board point for one of [player]'s pieces, in squares. */
    fun point(player: Int, token: Int, position: Int): dynamic {
        val p = BoardGeometry.point(session.state.seats[player].color, token, position, turns)
        val o = js("({})")
        o.x = p.x
        o.y = p.y
        o.scale = BoardGeometry.restScale(position)
        return o
    }

    fun legalMoves(): Array<dynamic> = Engine.legalMoves(session.state).map(::moveObject).toTypedArray()
    fun choices(die: Int): Array<dynamic> = session.choices(die).map(::moveObject).toTypedArray()
    fun forcedMove(): dynamic = session.forcedMove()?.let(::moveObject)
    fun botMove(): dynamic = moveObject(session.botMove())
    fun roll(): Array<dynamic> = session.roll().map(::eventObject).toTypedArray()
    fun move(token: Int, die: Int): Array<dynamic> = session.move(Move(token, die)).map(::eventObject).toTypedArray()
    fun save(): String = session.save()

    /** Ids of the options this game is played with. */
    fun options(): Array<String> = RuleOption.entries.filter { it.isOn(session.state.rules) }.map { it.name }.toTypedArray()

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
            is Event.SentBack -> { o.type = "sentBack"; o.player = event.player; o.token = event.token }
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

/**
 * [colors] are lower-case colour names in clockwise order; [bots] says which of them the computer plays;
 * [options] are the ids of the rule options that are on.
 */
@JsExport
fun newGame(colors: Array<String>, bots: Array<Boolean>, options: Array<String>): LudoGame {
    val seats = colors.mapIndexed { i, name -> Seat(PlayerColor.valueOf(name.uppercase()), bots[i]) }
    return LudoGame(GameSession(GameState.new(seats, rulesWith(options))))
}

/** Null when the save cannot be read. */
@JsExport
fun restoreGame(save: String): LudoGame? = GameSession.restore(save)?.let(::LudoGame)

/** Where everything goes on a screen of this size: `board`, `menu` and `stations` (by corner) as x, y, width, height. */
@JsExport
fun arrange(width: Double, height: Double): dynamic {
    val a = TableLayout.arrange(width, height)
    val out = js("({})")
    out.board = areaObject(a.board)
    out.menu = areaObject(a.menu)
    out.stations = a.stations.map(::areaObject).toTypedArray()
    return out
}

@JsExport
fun stationLayout(width: Double, height: Double, dice: Int): dynamic {
    val layout = TableLayout.station(width, height, dice)
    val out = js("({})")
    out.shape = layout.shape.name.lowercase()
    out.die = layout.die
    out.perLine = layout.perLine
    out.identity = layout.identity
    return out
}

@JsExport
fun facing(corner: Int): Int = Seating.facing(corner)

/** Index of the point nearest a tap, or -1. */
@JsExport
fun nearest(x: Double, y: Double, xs: Array<Double>, ys: Array<Double>): Int =
    BoardGeometry.nearest(x, y, xs.indices.map { BoardPoint(xs[it], ys[it]) }) ?: -1

private fun areaObject(area: Area): dynamic {
    val o = js("({})")
    o.x = area.x
    o.y = area.y
    o.width = area.width
    o.height = area.height
    return o
}

/** The rule options for the settings page: `id`, `title`, what `on` and `off` mean, and the id it `needs` to
 * have any effect. All are on by default. */
@JsExport
fun ruleOptions(): Array<dynamic> = RuleOption.entries.map {
    val o = js("({})")
    o.id = it.name
    o.title = it.title
    o.on = it.on
    o.off = it.off
    o.needs = it.needs?.name
    o
}.toTypedArray()

/** "How to play" for the given options, as `title` and `body` pairs. */
@JsExport
fun describeRules(options: Array<String>): Array<dynamic> = RuleBook.describe(rulesWith(options)).map {
    val o = js("({})")
    o.title = it.title
    o.body = it.body
    o
}.toTypedArray()

/** The dice to show for a bank: `value`, and `count` when one die stands for several. */
@JsExport
fun dieGroups(bank: Array<Int>): Array<dynamic> = bankDice(bank.toList()).map {
    val o = js("({})")
    o.value = it.value
    o.count = it.count
    o
}.toTypedArray()

private fun rulesWith(options: Array<String>): Rules =
    RuleOption.entries.fold(Rules()) { rules, option -> option.set(rules, option.name in options) }
