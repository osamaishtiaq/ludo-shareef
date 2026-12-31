package com.ludoshareef.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.ludoshareef.app.ui.*
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val game: GameViewModel by viewModels()
    private val haptics by lazy { HapticPlayer(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Palette.Night.toArgb())
        enableEdgeToEdge(bars, bars)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { game.haptics.collect(haptics::play) }
        }
        setContent {
            LudoTheme { Box(Modifier.fillMaxSize().background(Palette.Night)) { App() } }
        }
    }

    @Composable
    private fun App() {
        val ui by game.ui.collectAsStateWithLifecycle()
        val canResume by game.canResume.collectAsStateWithLifecycle()
        var showRules by rememberSaveable { mutableStateOf(false) }

        val now = ui
        if (now == null) {
            val vibration by game.vibration.collectAsStateWithLifecycle()
            HomeScreen(
                canResume, game::resume, game::start,
                onRules = { showRules = true },
                vibration = vibration.takeIf { haptics.isAvailable },
                onVibration = game::setVibration,
            )
        } else {
            BackHandler(onBack = game::leave)
            val actions = remember {
                GameActions(game::onRoll, game::onSelect, game::onPick, game::leave) { showRules = true }
            }
            GameScreen(now, rememberFold(), actions)
            now.places?.let { ResultDialog(it, game::playAgain, game::leave) }
        }
        if (showRules) RulesDialog { showRules = false }
    }

    /** The fold, when it divides the window in two. A fold lying flat does not count. */
    @Composable
    private fun rememberFold(): Fold? {
        val density = LocalDensity.current.density
        val feature by remember {
            WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this).map { info ->
                info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull { it.isSeparating }
            }
        }.collectAsStateWithLifecycle(null)
        return feature?.let {
            val horizontal = it.orientation == FoldingFeature.Orientation.HORIZONTAL
            Fold(
                isHorizontal = horizontal,
                start = (if (horizontal) it.bounds.top else it.bounds.left) / density,
                end = (if (horizontal) it.bounds.bottom else it.bounds.right) / density,
            )
        }
    }
}
