package com.ludoshareef.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ludoshareef.app.GameUi
import com.ludoshareef.app.PieceUi
import com.ludoshareef.app.PlayerUi
import com.ludoshareef.app.R
import com.ludoshareef.app.Texts
import com.ludoshareef.core.*

class GameActions(
    val roll: () -> Unit,
    val select: (Int) -> Unit,
    val pick: (Int) -> Unit,
    val leave: () -> Unit,
    val rules: () -> Unit,
)

/** [facePlayers] only matters with two or more people. */
@Composable
fun GameScreen(ui: GameUi, facePlayers: Boolean, actions: GameActions) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val table = TableLayout.arrange(maxWidth.value.toDouble(), maxHeight.value.toDouble())
        val turnToFace = facePlayers && ui.players.count { !it.isBot } > 1
        fun angle(player: PlayerUi) = if (turnToFace) Seating.facing(player.corner) else 0

        Box(Modifier.place(table.board)) {
            val yard = ui.players.firstOrNull { it.active }?.corner
            Board(ui, table.board.width.dp, yard, actions.pick)
            ui.flash?.let { Flash(it, angle(ui.players[ui.current]), Modifier.align(Alignment.Center)) }
        }
        for (player in ui.players) key(player.color) {
            Station(ui, player, table.stations[player.corner], angle(player), actions)
        }
        Image(
            painterResource(R.drawable.menu), "Menu",
            Modifier
                .place(table.menu)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) { menuOpen = true }
                .padding(8.dp),
        )
        // The sentences the screen no longer shows are still read aloud.
        Spacer(Modifier.size(1.dp).semantics { contentDescription = ui.status; liveRegion = LiveRegionMode.Polite })
    }
    if (menuOpen) CreamDialog("Menu", { menuOpen = false }) {
        EnamelButton("Keep playing", { menuOpen = false }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        QuietButton("How to play", { menuOpen = false; actions.rules() }, Modifier.fillMaxWidth(), Palette.Ink)
        Spacer(Modifier.height(10.dp))
        QuietButton("Leave game", { menuOpen = false; actions.leave() }, Modifier.fillMaxWidth(), Palette.Ink)
    }
}

private fun Modifier.place(area: Area) = offset(area.x.dp, area.y.dp).size(area.width.dp, area.height.dp)

// ---- board. The art is 15 squares plus a frame of 0.3 squares on each side.

private const val FRAME = 0.3f
private const val FULL = 15 + 2 * FRAME

/** Slightly wider than a square, so pieces stand out and are easy to tap. */
private const val PIECE = 1.1f

/** Wide enough for the points of the star to show around a piece. */
private const val STAR = 1.6f

/** The barrier's picture reaches past the square it stands on. */
private const val BARRIER = 1.3f

@Composable
private fun Board(ui: GameUi, size: Dp, activeCorner: Int?, onPick: (Int) -> Unit) {
    val square = size / FULL
    val now by rememberUpdatedState(ui)
    Box(
        Modifier.size(size).pointerInput(Unit) {
            // Small squares and big fingers: a tap goes to the nearest playable piece, or to where it would land.
            detectTapGestures { tap ->
                val unit = this.size.width / FULL
                val pieces = now.pieces.filter { it.player == now.current && it.token in now.movable }
                val targets = pieces.map { it.token to BoardPoint(it.x, it.y) } + now.landings.toList()
                BoardGeometry
                    .nearest((tap.x / unit - FRAME).toDouble(), (tap.y / unit - FRAME).toDouble(), targets.map { it.second })
                    ?.let { onPick(targets[it].first) }
            }
        },
    ) {
        Image(painterResource(R.drawable.board), null, Modifier.fillMaxSize().rotate(90f * ui.turns))
        activeCorner?.let { corner ->
            val x = if (corner == 0 || corner == 3) 0 else 9
            val y = if (corner < 2) 0 else 9
            Spacer(
                Modifier
                    .offset(square * (FRAME + x), square * (FRAME + y))
                    .size(square * 6)
                    .border(square * 0.12f, Palette.Ink)
                    .padding(square * 0.12f)
                    .border(square * 0.2f, Palette.Cream),
            )
        }
        if (ui.rules.killToEnterHome) for (player in ui.players) {
            // Drawn for a piece moving right, which is how the player in corner 0 enters.
            val at = BoardGeometry.point(player.color, 0, Track.COLUMN_FIRST, ui.turns)
            val across = square * BARRIER
            Image(
                painterResource(if (player.gateOpen) R.drawable.way_in else R.drawable.barrier), null,
                Modifier
                    .offset(square * (FRAME + at.x.toFloat()) - across / 2, square * (FRAME + at.y.toFloat()) - across / 2)
                    .size(across)
                    .rotate(90f * player.corner),
            )
        }
        for (star in ui.stars) {
            val across = square * STAR
            Image(
                painterResource(R.drawable.safe), null,
                Modifier
                    .offset(square * (FRAME + star.x.toFloat()) - across / 2, square * (FRAME + star.y.toFloat()) - across / 2)
                    .size(across),
            )
        }
        for (piece in ui.pieces) key(piece.player, piece.token) {
            Piece(piece, square, piece.player == ui.current && piece.token in ui.movable) { onPick(piece.token) }
        }
        if (ui.landings.isNotEmpty()) Landings(ui.landings.values.distinct(), square, Modifier.zIndex(2.5f))
    }
}

/** Turning dashed circles where the offered pieces would land, over any piece that is already there. */
@Composable
private fun Landings(spots: List<BoardPoint>, square: Dp, modifier: Modifier) {
    val turn by rememberInfiniteTransition(label = "landing")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "landing")
    // Read only while drawing, so the animation redraws this layer and nothing else.
    Canvas(modifier.fillMaxSize()) {
        val unit = square.toPx()
        val radius = unit * 0.56f
        val dash = (2 * Math.PI * radius / 16).toFloat()
        val dashes = PathEffect.dashPathEffect(floatArrayOf(dash, dash), -turn * 2 * dash)
        for (spot in spots) {
            val centre = Offset((FRAME + spot.x.toFloat()) * unit, (FRAME + spot.y.toFloat()) * unit)
            drawCircle(Palette.Cream, radius, centre, style = Stroke(unit * 0.2f))
            drawCircle(Palette.Ink, radius, centre, style = Stroke(unit * 0.13f, pathEffect = dashes))
        }
    }
}

@Composable
private fun Piece(piece: PieceUi, square: Dp, movable: Boolean, onPick: () -> Unit) {
    val travel = if (piece.gliding) tween<Offset>(140, easing = LinearEasing) else snap()
    val place by animateOffsetAsState(Offset(piece.x.toFloat(), piece.y.toFloat()), travel, label = "place")
    val rest by animateFloatAsState(piece.scale.toFloat() * if (piece.lifted) 1.2f else 1f, label = "scale")
    val pulse = if (movable) {
        rememberInfiniteTransition(label = "ready")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "ready")
    } else null
    val unit = with(LocalDensity.current) { square.toPx() }
    Box(
        Modifier
            .zIndex(if (piece.lifted) 3f else if (movable) 2f else if (piece.count > 1) 1.5f else 1f)
            .size(square * PIECE)
            .graphicsLayer {
                translationX = (FRAME + place.x - PIECE / 2) * unit
                translationY = (FRAME + place.y - PIECE / 2) * unit
                val scale = rest * (1f + 0.1f * (pulse?.value ?: 0f))
                scaleX = scale
                scaleY = scale
            }
            .drawWithContent {
                if (pulse != null) {
                    drawCircle(Palette.Ink, size.minDimension * 0.64f)
                    drawCircle(Palette.Cream, size.minDimension * 0.59f)
                }
                drawContent()
            }
            .semantics {
                contentDescription = "${Texts.color(piece.color)} piece ${piece.token + 1}"
                if (movable) {
                    role = Role.Button
                    onClick { onPick(); true }
                }
            },
    ) {
        Image(painterResource(piece.color.piece), null, Modifier.fillMaxSize())
        if (piece.count > 1) {
            // How many pieces are in this pile: two or more are safe.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(square * 0.17f, square * -0.17f)
                    .size(square * 0.62f)
                    .background(Palette.Cream, CircleShape)
                    .padding(1.5.dp)
                    .background(Palette.Ink, CircleShape),
                Alignment.Center,
            ) {
                val size = with(LocalDensity.current) { (square * 0.44f).toSp() }
                Text("${piece.count}", color = Palette.Cream, fontSize = size, lineHeight = size, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** A word or two over the middle of the board, turned to the player it is about. */
@Composable
private fun Flash(text: String, angle: Int, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Text(
        text,
        modifier
            .zIndex(4f)
            .rotate(angle.toFloat())
            .background(Palette.Ink, shape)
            .border(3.dp, Palette.Marigold, shape)
            .padding(horizontal = 22.dp, vertical = 10.dp)
            .clearAndSetSemantics { },
        Palette.Cream, fontSize = 26.sp, fontWeight = FontWeight.Black, lineHeight = 32.sp, maxLines = 1,
    )
}

// ---- stations: one beside each yard, holding that player's score and, on their turn, the dice

@Composable
private fun Station(ui: GameUi, player: PlayerUi, area: Area, angle: Int, actions: GameActions) {
    val sideways = angle % 180 != 0
    val width = if (sideways) area.height else area.width
    val height = if (sideways) area.width else area.height
    val dice = if (player.active) bankDice(ui.bank).size + (if (ui.isRollPhase) 1 else 0) else 0
    val layout = TableLayout.station(width, height, dice)

    // While it is time to roll, a tap anywhere in the player's corner rolls the die.
    val canRoll = player.active && ui.canRoll
    val rollAnywhere = if (canRoll) Modifier.pointerInput(Unit) { detectTapGestures { actions.roll() } } else Modifier
    Box(Modifier.place(area).then(rollAnywhere), Alignment.Center) {
        Box(Modifier.requiredSize(width.dp, height.dp).rotate(angle.toFloat()), Alignment.Center) {
            val gap = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            val stack = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
            val content: @Composable () -> Unit = {
                Identity(player, ui.rules.killToEnterHome, layout.identity.dp)
                if (player.active) FlowRow(
                    horizontalArrangement = gap, verticalArrangement = stack, maxItemsInEachRow = layout.perLine,
                ) { Dice(ui, layout.die.dp, actions) }
            }
            if (layout.shape == StationShape.ROW) {
                Row(horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically) { content() }
            } else {
                Column(verticalArrangement = stack, horizontalAlignment = Alignment.CenterHorizontally) { content() }
            }
        }
    }
}

/**
 * The player's piece, their medal if a kill is needed (empty until they have one), and a dot for each piece at home.
 * [unit] is 1 dp, or more where there is room.
 */
@Composable
private fun Identity(player: PlayerUi, killToEnterHome: Boolean, unit: Dp) = Column(
    Modifier
        .size(unit * TableLayout.IDENTITY_WIDTH.toFloat(), unit * TableLayout.IDENTITY_HEIGHT.toFloat())
        .clearAndSetSemantics {
            val gate = if (!killToEnterHome) "" else if (player.gateOpen) "gate open, " else "no capture yet, "
            contentDescription = "${player.name}, $gate${player.home} of 4 home"
            selected = player.active
        },
    Arrangement.SpaceBetween,
    Alignment.CenterHorizontally,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(player.color.piece), null, Modifier.size(unit * (if (killToEnterHome) 32 else 40), unit * 40))
        if (killToEnterHome) {
            Image(painterResource(if (player.gateOpen) R.drawable.medal_won else R.drawable.medal_empty), null, Modifier.size(unit * 32, unit * 40))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(unit * 3)) {
        repeat(4) {
            val filled = it < player.home
            Spacer(
                Modifier.size(unit * 8)
                    .background(if (filled) Palette.Marigold else Color.Transparent, CircleShape)
                    .border(1.5.dp, if (filled) Palette.Marigold else Palette.Sand, CircleShape),
            )
        }
    }
}

@Composable
private fun Dice(ui: GameUi, size: Dp, actions: GameActions) {
    val shape = RoundedCornerShape(size / 5)
    val dice = bankDice(ui.bank)
    val chosen = dice.indexOfFirst { it.value == ui.selected } // with two equal numbers, only one is about to be spent
    dice.forEachIndexed { i, (value, count) ->
        Box(
            Modifier
                .size(size)
                .clip(shape)
                .selectable(i == chosen, enabled = value in ui.usable, role = Role.RadioButton) { actions.select(value) }
                .background(if (i == chosen) Palette.Magenta else Color.Transparent)
                .padding(size / 14),
        ) {
            Image(painterResource(dieArt(value)), if (count > 1) "Use $value, $count left" else "Use $value", Modifier.fillMaxSize())
            if (count > 1) Text(
                "×$count",
                Modifier.align(Alignment.TopEnd).background(Palette.Ink, CircleShape).padding(horizontal = 5.dp),
                Palette.Cream, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold,
            )
        }
    }
    if (!ui.isRollPhase) return
    val spin by animateFloatAsState(if (ui.rolling) 360f else 0f, if (ui.rolling) tween(420, easing = LinearEasing) else snap(), label = "spin")
    val beckon = if (ui.canRoll) {
        rememberInfiniteTransition(label = "roll")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "roll")
    } else null
    Image(
        painterResource(dieArt(ui.dieFace)), "Roll",
        Modifier
            .size(size)
            .clip(shape)
            .clickable(ui.canRoll, role = Role.Button, onClick = actions.roll)
            .background(if (ui.canRoll) Palette.Magenta else Color.Transparent)
            .padding(size / 14)
            .graphicsLayer {
                rotationZ = spin
                val scale = 1f - 0.1f * (beckon?.value ?: 0f)
                scaleX = scale
                scaleY = scale
            },
    )
}

@Composable
fun ResultDialog(places: List<PlayerUi>, onAgain: () -> Unit, onHome: () -> Unit) {
    val winner = places.first().name
    CreamDialog(if (winner == Texts.YOU) "You win!" else "$winner wins!", onHome) {
        places.forEachIndexed { i, player ->
            Row(Modifier.padding(vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Text("${i + 1}", color = Palette.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Image(painterResource(player.color.piece), null, Modifier.size(34.dp))
                Text(player.name, color = Palette.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(16.dp))
        EnamelButton("Play again", onAgain, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        QuietButton("Change players", onHome, Modifier.fillMaxWidth(), Palette.Ink)
    }
}
