package com.ludoshareef.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ludoshareef.core.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PieceUi(
    val player: Int,
    val token: Int,
    val color: PlayerColor,
    val x: Double,
    val y: Double,
    val scale: Double,
    /** Pieces in the pile this one is on top of, else 1. */
    val count: Int = 1,
    val lifted: Boolean = false,
    /** True while the piece should travel to its position instead of appearing there. */
    val gliding: Boolean = false,
)

data class PlayerUi(
    val color: PlayerColor,
    val name: String,
    val gateOpen: Boolean,
    val home: Int,
    val active: Boolean,
    /** Which corner the player's yard is in, see [Seating]. */
    val corner: Int,
    val isBot: Boolean,
)

data class GameUi(
    val players: List<PlayerUi>,
    val pieces: List<PieceUi>,
    /** Quarter turns applied to the board. */
    val turns: Int,
    /** What this game is played by, which may differ from the settings. */
    val rules: Rules,
    /** For screen readers. */
    val status: String = "",
    /** A word or two shown over the board for a moment. */
    val flash: String? = null,
    val bank: List<Int> = emptyList(),
    val usable: Set<Int> = emptySet(),
    val selected: Int? = null,
    /** Pieces of the current player that can use the selected number. */
    val movable: Set<Int> = emptySet(),
    val current: Int = 0,
    /** Safe squares under a piece. */
    val stars: List<BoardPoint> = emptyList(),
    /** Where each movable piece would land. */
    val landings: Map<Int, BoardPoint> = emptyMap(),
    /** True while the current player is still rolling, so the die is shown. */
    val isRollPhase: Boolean = true,
    /** Null until the die is rolled, so an old number is never taken for a new one. */
    val dieFace: Int? = null,
    val rolling: Boolean = false,
    val canRoll: Boolean = false,
    /** Final order, once the game is over. */
    val places: List<PlayerUi>? = null,
)

/** Runs one game: asks the engine, plays back its events, and waits for the player. */
class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SaveStore(app)
    private val _ui = MutableStateFlow<GameUi?>(null)

    /** Null while no game is on screen. */
    val ui: StateFlow<GameUi?> = _ui.asStateFlow()

    private val _canResume = MutableStateFlow(savedSession() != null)
    val canResume: StateFlow<Boolean> = _canResume.asStateFlow()

    private val settings = SettingsStore(app)
    private val _vibration = MutableStateFlow(settings.vibration)
    val vibration: StateFlow<Boolean> = _vibration.asStateFlow()

    private val _facePlayers = MutableStateFlow(settings.facePlayers)
    val facePlayers: StateFlow<Boolean> = _facePlayers.asStateFlow()

    private val _rules = MutableStateFlow(settings.rules)

    /** Rules for the next game. */
    val rules: StateFlow<Rules> = _rules.asStateFlow()

    private val _haptics = MutableSharedFlow<Haptic>(extraBufferCapacity = 4)

    /** Vibrations to play now. Nothing is kept for later, so none are felt after coming back to the app. */
    val haptics: SharedFlow<Haptic> = _haptics.asSharedFlow()

    private lateinit var session: GameSession
    private lateinit var names: List<String>
    private lateinit var texts: Texts
    private var turns = 0
    private var loop: Job? = null
    private var roll: CompletableDeferred<Unit>? = null
    private var pick: CompletableDeferred<Move>? = null

    fun start(seats: List<Seat>) = open(GameSession(GameState.new(seats, _rules.value)))

    fun resume() {
        savedSession()?.let(::open) ?: leave()
    }

    fun playAgain() = start(session.state.seats)

    fun leave() {
        loop?.cancel()
        _ui.value = null
        _canResume.value = savedSession() != null
    }

    fun setVibration(on: Boolean) {
        settings.vibration = on
        _vibration.value = on
        if (on) _haptics.tryEmit(Haptic.SIX) // so the player feels what they turned on
    }

    fun setRules(rules: Rules) {
        settings.rules = rules
        _rules.value = rules
    }

    fun setFacePlayers(on: Boolean) {
        settings.facePlayers = on
        _facePlayers.value = on
    }

    fun onRoll() { roll?.complete(Unit) }

    fun onSelect(die: Int) {
        val ui = _ui.value ?: return
        if (die in ui.usable) offer(die)
    }

    fun onPick(token: Int) {
        val ui = _ui.value ?: return
        val die = ui.selected ?: return
        if (token in ui.movable) pick?.complete(Move(token, die))
    }

    private fun savedSession() = store.read()?.let(GameSession::restore)

    private fun open(newSession: GameSession) {
        loop?.cancel()
        session = newSession
        val seats = session.state.seats
        val people = seats.count { !it.isBot }
        names = seats.map { if (people == 1 && !it.isBot) Texts.YOU else Texts.color(it.color) }
        texts = Texts(names)
        turns = Seating.turns(seats)
        _ui.value = GameUi(players = players(), pieces = pieces(), turns = turns, rules = session.state.rules)
        loop = viewModelScope.launch { run() }
    }

    private suspend fun run() {
        refresh()
        while (session.state.phase != Phase.OVER) {
            val events = if (session.state.phase == Phase.ROLL) {
                if (session.isBotTurn) delay(450) else askForRoll()
                session.roll()
            } else {
                session.move(nextMove())
            }
            store.write(session.save())
            for (event in events) play(event)
            refresh()
        }
        store.write(null)
        val players = players()
        edit { copy(places = session.state.ranking.map(players::get)) }
    }

    private suspend fun nextMove(): Move {
        if (session.isBotTurn) {
            delay(500)
            return session.botMove()
        }
        session.forcedMove()?.let {
            delay(350)
            return it
        }
        return askForMove()
    }

    // ---- asking the player

    private suspend fun askForRoll() {
        val state = session.state
        val status = if (state.sixesInARow == 0) texts.roll(state.current) else Texts.ROLL_AGAIN
        val answer = CompletableDeferred<Unit>().also { roll = it }
        edit { copy(status = status, canRoll = true) }
        answer.await()
        edit { copy(canRoll = false) }
    }

    private suspend fun askForMove(): Move {
        val usable = Engine.legalMoves(session.state).map { it.die }.toSet()
        val answer = CompletableDeferred<Move>().also { pick = it }
        edit { copy(usable = usable, status = texts.pick(usable.size, usable.max())) }
        offer(usable.max())
        val move = answer.await()
        edit { copy(usable = emptySet(), selected = null, movable = emptySet(), landings = emptyMap()) }
        return move
    }

    private fun offer(die: Int) {
        val state = session.state
        val moves = session.choices(die)
        val color = state.seats[state.current].color
        edit {
            copy(
                selected = die,
                movable = moves.map { it.token }.toSet(),
                landings = moves.associate { move ->
                    val end = checkNotNull(Engine.destination(state, move))
                    move.token to BoardGeometry.point(color, move.token, end, turns)
                },
            )
        }
    }

    // ---- playing back events

    private suspend fun play(event: Event) {
        if (event !is Event.Rolled) feel(event) // a roll is felt when the die lands
        when (event) {
            is Event.Rolled -> {
                rollTo(event)
                edit { copy(bank = bank + event.value, isRollPhase = false) }
            }
            is Event.Moved -> walk(event)
            is Event.Captured -> put(event.player, event.token, Track.YARD, lifted = false)
            is Event.SentBack -> put(event.player, event.token, Track.YARD, lifted = false)
            is Event.GateOpened -> edit { copy(players = players()) }
            else -> Unit
        }
        val text = texts.of(event) ?: return
        // A computer without a move is routine: leave the die in view for a beat and carry on.
        val routine = event is Event.NumbersLost && session.state.seats[event.player].isBot
        edit { copy(status = text, flash = if (routine) null else texts.short(event)) }
        delay(if (event is Event.NumbersLost) 600 else 850)
        edit { copy(flash = null) }
    }

    private suspend fun walk(event: Event.Moved) {
        for (position in event.path) {
            put(event.player, event.token, position, lifted = true)
            delay(150)
        }
        put(event.player, event.token, event.path.last(), lifted = false)
    }

    private fun put(player: Int, token: Int, position: Int, lifted: Boolean) {
        val at = BoardGeometry.point(session.state.seats[player].color, token, position, turns)
        edit {
            copy(pieces = pieces.map {
                if (it.player != player || it.token != token) it
                else it.copy(x = at.x, y = at.y, scale = BoardGeometry.restScale(position), count = 1, lifted = lifted, gliding = true)
            })
        }
    }

    private fun feel(event: Event) {
        if (!_vibration.value) return
        hapticFor(event) { !session.state.seats[it].isBot }?.let(_haptics::tryEmit)
    }

    private suspend fun rollTo(event: Event.Rolled) {
        val value = event.value
        edit { copy(rolling = true) }
        repeat(7) { i ->
            edit { copy(dieFace = 1 + (value + i * 2 + 1) % 6) }
            delay(60)
        }
        edit { copy(rolling = false, dieFace = value) }
        feel(event)
        delay(300)
    }

    // ---- state for the screen

    private fun edit(change: GameUi.() -> GameUi) = _ui.update { it?.change() }

    private fun refresh() {
        val state = session.state
        edit {
            copy(
                players = players(),
                pieces = pieces(),
                stars = BoardGeometry.coveredStars(state, turns),
                bank = state.bank,
                current = state.current,
                isRollPhase = state.phase == Phase.ROLL,
                dieFace = null,
                status = if (session.isBotTurn) texts.playing(state.current) else status,
            )
        }
    }

    private fun players(): List<PlayerUi> = session.state.let { state ->
        state.seats.mapIndexed { i, seat ->
            PlayerUi(
                color = seat.color,
                name = names[i],
                gateOpen = state.gateOpen(i),
                home = state.positions[i].count { it == Track.HOME },
                active = i == state.current && state.phase != Phase.OVER,
                corner = Seating.corner(seat.color, turns),
                isBot = seat.isBot,
            )
        }
    }

    private fun pieces(): List<PieceUi> = BoardGeometry.placements(session.state, turns).map {
        PieceUi(it.player, it.token, session.state.seats[it.player].color, it.x, it.y, it.scale, it.count)
    }
}
