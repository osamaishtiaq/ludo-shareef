package com.ludoshareef.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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

class GameActions(
    val roll: () -> Unit,
    val select: (Int) -> Unit,
    val pick: (Int) -> Unit,
    val leave: () -> Unit,
    val rules: () -> Unit,
)

/** [fold] is in dp from the top left of the window. */
@Composable
fun GameScreen(ui: GameUi, fold: Fold?, actions: GameActions) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val left = insets.calculateLeftPadding(LocalLayoutDirection.current).value
    val top = insets.calculateTopPadding().value
    BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
        val shift = if (fold?.isHorizontal == true) top else left
        val layout = chooseLayout(
            maxWidth.value, maxHeight.value,
            fold?.let { it.copy(start = it.start - shift, end = it.end - shift) },
        )
        val roomy = maxHeight >= 640.dp && (layout.isBeside || (layout.board >= 600 && maxHeight.value - layout.board >= 330))
        val board: @Composable () -> Unit = { Board(ui, layout.board.dp, actions.pick) }
        val bar: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                QuietButton("Leave", actions.leave)
                QuietButton("Rules", actions.rules)
            }
        }
        val gap = Arrangement.spacedBy(8.dp)
        val besideHeight = maxOf(layout.board.dp, minOf(maxHeight, 380.dp))

        if (layout.isBeside) {
            val split = layout.splitStart
            Row(Modifier.fillMaxSize(), if (split == null) Arrangement.Center else Arrangement.Start, Alignment.CenterVertically) {
                if (split == null) board() else Box(Modifier.width(split.dp), Alignment.Center) { board() }
                Spacer(Modifier.width(12.dp + ((layout.splitEnd ?: 0f) - (split ?: 0f)).dp))
                Column(Modifier.width(layout.panel.dp).height(besideHeight), gap) {
                    bar()
                    Players(ui.players, if (roomy) 1 else 2, roomy)
                    Spacer(Modifier.weight(1f))
                    Tray(ui, actions)
                }
            }
        } else if (layout.splitStart != null) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(layout.splitStart.dp), Alignment.Center) { board() }
                Spacer(Modifier.height((layout.splitEnd!! - layout.splitStart).dp))
                Column(Modifier.weight(1f).padding(12.dp), gap) {
                    bar()
                    Players(ui.players, 2, roomy = false)
                    Spacer(Modifier.weight(1f))
                    Tray(ui, actions)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().wrapContentWidth().width(layout.board.dp), gap) {
                bar()
                Spacer(Modifier.weight(1f))
                Players(ui.players, 2, roomy)
                board()
                Tray(ui, actions)
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ---- board. The art is 15 squares plus a frame of 0.6 squares on each side.

private const val FRAME = 0.6f
private const val FULL = 15 + 2 * FRAME

@Composable
private fun Board(ui: GameUi, size: Dp, onPick: (Int) -> Unit) {
    val square = size / FULL
    Box(Modifier.size(size)) {
        Image(painterResource(R.drawable.board), null, Modifier.fillMaxSize())
        for (spot in ui.landings) {
            val across = square * 0.72f
            Spacer(
                Modifier
                    .offset(square * (FRAME + spot.x.toFloat()) - across / 2, square * (FRAME + spot.y.toFloat()) - across / 2)
                    .size(across)
                    .drawWithContent {
                        val dash = this.size.minDimension / 7
                        drawCircle(Palette.Ink, style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
                    },
            )
        }
        for (piece in ui.pieces) key(piece.player, piece.token) {
            Piece(piece, square, piece.player == ui.current && piece.token in ui.movable) { onPick(piece.token) }
        }
    }
}

@Composable
private fun Piece(piece: PieceUi, square: Dp, movable: Boolean, onPick: () -> Unit) {
    val travel = if (piece.gliding) tween<Offset>(140, easing = LinearEasing) else snap()
    val place by animateOffsetAsState(Offset(piece.x.toFloat(), piece.y.toFloat()), travel, label = "place")
    val scale by animateFloatAsState(if (piece.lifted) 1.15f else piece.scale.toFloat(), label = "scale")
    val pulse = if (movable) {
        rememberInfiniteTransition(label = "ready")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "ready")
    } else null
    val unit = with(LocalDensity.current) { square.toPx() }
    Box(
        Modifier
            .zIndex(if (piece.lifted) 3f else if (movable) 2f else 1f)
            .size(square)
            .graphicsLayer {
                translationX = (FRAME + place.x - 0.5f) * unit
                translationY = (FRAME + place.y - 0.5f - if (piece.lifted) 0.12f else 0f) * unit
                scaleX = scale
                scaleY = scale
            }
            .drawWithContent {
                drawContent()
                pulse?.let {
                    val radius = size.minDimension * (0.58f + 0.07f * it.value)
                    val centre = center.copy(y = size.height * 0.47f)
                    drawCircle(Palette.Cream, radius + 2.dp.toPx(), centre, style = Stroke(2.dp.toPx()))
                    drawCircle(Palette.Ink, radius, centre, style = Stroke(3.dp.toPx()))
                }
            }
            .then(
                if (movable) Modifier.clickable(null, null, role = Role.Button, onClick = onPick) else Modifier,
            )
            .semantics { contentDescription = "${Texts.color(piece.color)} piece ${piece.token + 1}" },
    ) { Image(painterResource(piece.color.piece), null, Modifier.fillMaxSize()) }
}

// ---- players

@Composable
private fun Players(players: List<PlayerUi>, columns: Int, roomy: Boolean) =
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in players.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (player in row) PlayerCard(player, roomy, Modifier.weight(1f))
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

@Composable
private fun PlayerCard(player: PlayerUi, roomy: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .background(if (player.active) Palette.Ink else Palette.Panel, shape)
            .border(2.dp, if (player.active) Palette.Marigold else Color.Transparent, shape)
            .padding(horizontal = if (roomy) 12.dp else 8.dp, vertical = if (roomy) 10.dp else 5.dp)
            .semantics(mergeDescendants = true) { selected = player.active },
        Arrangement.spacedBy(if (roomy) 12.dp else 8.dp),
        Alignment.CenterVertically,
    ) {
        Image(painterResource(player.color.piece), null, Modifier.size(if (roomy) 40.dp else 28.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(player.name, Modifier.weight(1f), Palette.Cream, fontSize = if (roomy) 17.sp else 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Row(
                    Modifier.clearAndSetSemantics { contentDescription = "${player.home} of 4 home" },
                    Arrangement.spacedBy(3.dp),
                ) {
                    repeat(4) {
                        val filled = it < player.home
                        Spacer(
                            Modifier.size(if (roomy) 12.dp else 8.dp)
                                .background(if (filled) Palette.Marigold else Color.Transparent, CircleShape)
                                .border(1.5.dp, if (filled) Palette.Marigold else Palette.Sand, CircleShape),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(if (player.gateOpen) R.drawable.gate_open else R.drawable.gate_locked), null, Modifier.size(if (roomy) 18.dp else 14.dp))
                Text(
                    if (player.gateOpen) "Gate open" else "No kill yet", Modifier.padding(start = 4.dp),
                    Palette.Sand, fontSize = if (roomy) 14.sp else 12.sp, lineHeight = 16.sp, maxLines = 1,
                )
            }
        }
    }
}

// ---- dice

@Composable
private fun Tray(ui: GameUi, actions: GameActions) = Row(
    Modifier.fillMaxWidth().background(Palette.Panel, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
    Arrangement.spacedBy(12.dp),
) {
    Column(Modifier.weight(1f)) {
        Box(Modifier.heightIn(min = 40.dp).semantics { liveRegion = LiveRegionMode.Polite }, Alignment.CenterStart) {
            Text(ui.status, color = if (ui.loud) Palette.Marigold else Palette.Cream, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp)
        }
        Row(Modifier.height(48.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            val chosen = ui.bank.indexOf(ui.selected ?: 0) // with two equal numbers, only one is about to be spent
            ui.bank.forEachIndexed { i, value ->
                val shape = RoundedCornerShape(10.dp)
                Image(
                    painterResource(dieArt(value)), "Use $value",
                    Modifier
                        .size(46.dp)
                        .clip(shape)
                        .selectable(i == chosen, enabled = value in ui.usable, role = Role.RadioButton) { actions.select(value) }
                        .background(if (i == chosen) Palette.Marigold else Color.Transparent)
                        .border(2.dp, if (i == chosen) Palette.Ink else Color.Transparent, shape)
                        .padding(4.dp),
                )
            }
        }
    }
    val spin by animateFloatAsState(if (ui.rolling) 360f else 0f, if (ui.rolling) tween(420, easing = LinearEasing) else snap(), label = "spin")
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .width(84.dp)
            .clip(shape)
            .clickable(ui.canRoll, role = Role.Button, onClick = actions.roll)
            .background(if (ui.canRoll) Palette.Magenta else Color.Transparent)
            .border(2.dp, if (ui.canRoll) Palette.Ink else Palette.Line, shape)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(dieArt(ui.dieFace)), null, Modifier.size(56.dp).graphicsLayer { rotationZ = spin })
        Text(if (ui.canRoll) "Roll" else "", color = Palette.Cream, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
    }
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
