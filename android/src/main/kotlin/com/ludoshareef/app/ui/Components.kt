package com.ludoshareef.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ludoshareef.app.R
import com.ludoshareef.core.PlayerColor
import com.ludoshareef.core.RuleBook
import com.ludoshareef.core.Rules

@Composable
fun LudoTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Palette.Marigold,
        onPrimary = Palette.Ink,
        background = Palette.Night,
        onBackground = Palette.Cream,
        surface = Palette.Panel,
        onSurface = Palette.Cream,
        outline = Palette.Line,
    ),
    content = content,
)

val PlayerColor.piece: Int
    get() = when (this) {
        PlayerColor.RED -> R.drawable.piece_red
        PlayerColor.GREEN -> R.drawable.piece_green
        PlayerColor.YELLOW -> R.drawable.piece_yellow
        PlayerColor.BLUE -> R.drawable.piece_blue
    }

/** [value] is null for a die that has not been rolled yet. */
fun dieArt(value: Int?): Int = when (value) {
    null -> R.drawable.die_ready
    1 -> R.drawable.die_1
    2 -> R.drawable.die_2
    3 -> R.drawable.die_3
    4 -> R.drawable.die_4
    5 -> R.drawable.die_5
    else -> R.drawable.die_6
}

/** Painted like the pieces: flat colour, dark outline, a solid lower edge that sinks when pressed. */
@Composable
fun EnamelButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, fill: Color = Palette.Marigold) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .clip(shape)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .background(Palette.Ink)
            .padding(top = if (pressed) 3.dp else 0.dp, bottom = if (pressed) 1.dp else 4.dp)
            .border(2.dp, Palette.Ink, shape)
            .background(fill, shape)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Palette.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, ink: Color = Palette.Cream) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .border(2.dp, if (ink == Palette.Cream) Palette.Line else ink, shape)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = ink, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
}

@Composable
fun CreamDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(18.dp)
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .background(Palette.Cream, shape)
                .border(3.dp, Palette.Ink, shape)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                title,
                Modifier.semantics { heading() },
                color = Palette.Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun RulesDialog(rules: Rules, onDismiss: () -> Unit) = CreamDialog("How to play", onDismiss) {
    for ((name, detail) in RuleBook.describe(rules)) {
        Text(name, color = Palette.Ink, fontWeight = FontWeight.Bold)
        Text(detail, Modifier.padding(bottom = 12.dp), color = Palette.Ink)
    }
    EnamelButton("Close", onDismiss)
}
