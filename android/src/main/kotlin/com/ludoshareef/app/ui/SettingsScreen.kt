package com.ludoshareef.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludoshareef.core.RuleOption
import com.ludoshareef.core.Rules
import kotlinx.coroutines.launch

/** [vibration] is null on devices that cannot vibrate, which hides the switch. */
@Composable
fun SettingsScreen(
    rules: Rules,
    onRules: (Rules) -> Unit,
    vibration: Boolean?,
    onVibration: (Boolean) -> Unit,
    facePlayers: Boolean,
    onFacePlayers: (Boolean) -> Unit,
    onHowToPlay: () -> Unit,
    onBack: () -> Unit,
) = Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), Alignment.TopCenter) {
    Column(Modifier.verticalScroll(rememberScrollState()).widthIn(max = 520.dp).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Settings", Modifier.weight(1f).semantics { heading() },
                Palette.Cream, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            )
            QuietButton("Done", onBack)
        }
        Section("Rules")
        Text("Used from the next game you start.", color = Palette.Sand, fontSize = 14.sp)
        for (option in RuleOption.entries) {
            Setting(
                option.title, option.isOn(rules), option.on, option.off,
                enabled = option.needs?.isOn(rules) ?: true,
            ) { onRules(option.set(rules, it)) }
        }
        QuietButton("How to play with these rules", onHowToPlay, Modifier.fillMaxWidth().padding(top = 8.dp))
        Section("This device")
        Setting(
            "Turn dice to face each player (2+ people)", facePlayers,
            "Your dice turn towards your side of the table. Playing alone against the computer, everything stays upright.",
            "Everything stays upright, for passing the device around.",
            onChange = onFacePlayers,
        )
        if (vibration != null) Setting(
            "Vibration", vibration,
            "The device buzzes for your rolls, captures and wins.",
            "The game never vibrates.",
            onChange = onVibration,
        )
    }
}

@Composable
private fun Section(text: String) = Text(
    text, Modifier.padding(top = 24.dp, bottom = 2.dp).semantics { heading() },
    Palette.Marigold, fontSize = 18.sp, fontWeight = FontWeight.Bold,
)

@Composable
private fun Setting(
    title: String,
    on: Boolean,
    whenOn: String,
    whenOff: String,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange)
                .heightIn(min = 56.dp)
                .alpha(if (enabled) 1f else 0.4f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f).padding(end = 12.dp), Palette.Cream)
            Switch(
                on, null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = Palette.Marigold, checkedThumbColor = Palette.Ink, checkedBorderColor = Palette.Ink,
                    uncheckedTrackColor = Palette.Panel, uncheckedThumbColor = Palette.Sand, uncheckedBorderColor = Palette.Ink,
                ),
            )
        }
        Explain(title, on, whenOn, whenOff)
    }

/** A tooltip that says what both choices mean. Opens on a tap, since there is nothing to hover with. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Explain(title: String, on: Boolean, whenOn: String, whenOff: String) {
    val state = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            RichTooltip(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                colors = TooltipDefaults.richTooltipColors(Palette.Cream, Palette.Ink, Palette.Ink, Palette.Ink),
            ) {
                Column(Modifier.padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                    Meaning("On", whenOn, on)
                    Meaning("Off", whenOff, !on)
                }
            }
        },
        state = state,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { scope.launch { state.show() } }
                .semantics { contentDescription = "What does this do? $title" },
            Alignment.Center,
        ) {
            Box(Modifier.size(24.dp).border(2.dp, Palette.Sand, CircleShape), Alignment.Center) {
                Text("?", color = Palette.Sand, fontSize = 14.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Meaning(choice: String, text: String, inUse: Boolean) = Column {
    Text(if (inUse) "$choice (now)" else choice, fontWeight = FontWeight.Bold)
    Text(text)
}
