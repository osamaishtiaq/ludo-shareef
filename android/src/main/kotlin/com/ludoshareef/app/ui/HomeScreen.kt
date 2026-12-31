package com.ludoshareef.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludoshareef.app.R
import com.ludoshareef.app.Texts
import com.ludoshareef.core.PlayerColor
import com.ludoshareef.core.PlayerColor.*
import com.ludoshareef.core.Rules
import com.ludoshareef.core.Seat

private val SEATS = mapOf(2 to listOf(RED, YELLOW), 3 to listOf(RED, GREEN, YELLOW), 4 to PlayerColor.entries.toList())

/** [vibration] is null on devices that cannot vibrate, which hides the switch. */
@Composable
fun HomeScreen(
    canResume: Boolean,
    onResume: () -> Unit,
    onStart: (List<Seat>, Rules) -> Unit,
    onRules: () -> Unit,
    vibration: Boolean?,
    onVibration: (Boolean) -> Unit,
    facePlayers: Boolean,
    onFacePlayers: (Boolean) -> Unit,
) {
    var count by rememberSaveable { mutableIntStateOf(2) }
    var bots by rememberSaveable { mutableStateOf(listOf(false, true, true, true)) }
    var captureBonus by rememberSaveable { mutableStateOf(true) }
    var homeBonus by rememberSaveable { mutableStateOf(true) }

    val setup: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (canResume) EnamelButton("Continue your game", onResume, Modifier.fillMaxWidth(), Palette.Cream)
            Heading("Players")
            Segments(listOf(2, 3, 4), count, { "$it" }, { count = it }, Modifier.fillMaxWidth())
            for (color in SEATS.getValue(count)) Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(color.piece), null, Modifier.size(34.dp))
                Text(Texts.color(color), Modifier.weight(1f).padding(start = 10.dp), Palette.Cream, fontWeight = FontWeight.Bold)
                Segments(
                    listOf(false, true), bots[color.ordinal], { if (it) "Computer" else "Person" },
                    { bot -> bots = bots.mapIndexed { i, old -> if (i == color.ordinal) bot else old } },
                    Modifier.width(220.dp).semantics { contentDescription = Texts.color(color) },
                )
            }
            if (SEATS.getValue(count).count { !bots[it.ordinal] } > 1) {
                Option("Turn dice to face each player", facePlayers, onFacePlayers)
            }
            Heading("Bonus rolls")
            Option("For a kill", captureBonus) { captureBonus = it }
            Option("For bringing a piece home", homeBonus) { homeBonus = it }
            EnamelButton("Start game", {
                onStart(SEATS.getValue(count).map { Seat(it, bots[it.ordinal]) }, Rules(captureBonus, homeBonus))
            }, Modifier.fillMaxWidth())
            QuietButton("How to play", onRules, Modifier.fillMaxWidth())
            if (vibration != null) Option("Vibration", vibration, onVibration)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Trim(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)))
        BoxWithConstraints(
            Modifier.weight(1f).windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ),
        ) {
            val scroll = Modifier.verticalScroll(rememberScrollState())
            val heroWidth = if (maxHeight < 480.dp) 0.62f else 0.9f
            if (maxWidth >= 720.dp) {
                Row(Modifier.fillMaxSize().padding(horizontal = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), Alignment.Center) { Hero(heroWidth) }
                    Spacer(Modifier.width(32.dp))
                    Box(Modifier.weight(1f), Alignment.Center) {
                        Box(scroll.widthIn(max = 420.dp).padding(vertical = 16.dp)) { setup() }
                    }
                }
            } else {
                Column(scroll.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Hero(0.86f)
                        setup()
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(width: Float) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Image(painterResource(R.drawable.peacock), null, Modifier.widthIn(max = 280.dp).fillMaxWidth(width * 0.72f).aspectRatio(348f / 214f))
    Image(painterResource(R.drawable.lettering), "Ludo Shareef", Modifier.widthIn(max = 380.dp).fillMaxWidth(width).aspectRatio(400f / 186f))
    Text("لُڈو شریف", color = Palette.Marigold, fontSize = 28.sp, lineHeight = 52.sp)
}

/** The truck-art border, repeated across the width. */
@Composable
private fun Trim(modifier: Modifier) {
    val tile = painterResource(R.drawable.trim)
    Spacer(
        modifier.fillMaxWidth().height(22.dp).clipToBounds().drawBehind {
            val step = Size(60.dp.toPx(), 22.dp.toPx())
            var x = 0f
            while (x < size.width) {
                translate(left = x) { with(tile) { draw(step) } }
                x += step.width
            }
        },
    )
}

@Composable
private fun Heading(text: String) =
    Text(text, Modifier.padding(top = 6.dp), Palette.Cream, fontWeight = FontWeight.Bold)

@Composable
private fun Option(text: String, on: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 44.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(text, Modifier.weight(1f), Palette.Cream)
    Switch(
        on, null,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Palette.Marigold, checkedThumbColor = Palette.Ink, checkedBorderColor = Palette.Ink,
            uncheckedTrackColor = Palette.Panel, uncheckedThumbColor = Palette.Sand, uncheckedBorderColor = Palette.Ink,
        ),
    )
}

@Composable
private fun <T> Segments(items: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.clip(shape).background(Palette.Panel).border(2.dp, Palette.Ink, shape).selectableGroup()) {
        for (item in items) {
            val on = item == selected
            Box(
                Modifier
                    .weight(1f)
                    .selectable(on, role = Role.RadioButton) { onSelect(item) }
                    .padding(2.dp)
                    .background(if (on) Palette.Cream else Palette.Panel, RoundedCornerShape(10.dp))
                    .heightIn(min = 44.dp),
                Alignment.Center,
            ) {
                Text(label(item), color = if (on) Palette.Ink else Palette.Cream, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}
