package com.ludoshareef.app

import android.os.Bundle
import android.view.WindowManager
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.ludoshareef.app.ui.*
import com.ludoshareef.core.Fold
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

        var showSettings by rememberSaveable { mutableStateOf(false) }
        val rules by game.rules.collectAsStateWithLifecycle()

        val now = ui
        if (now == null && showSettings) {
            val facePlayers by game.facePlayers.collectAsStateWithLifecycle()
            val vibration by game.vibration.collectAsStateWithLifecycle()
            BackHandler { showSettings = false }
            SettingsScreen(
                rules, game::setRules,
                vibration.takeIf { haptics.isAvailable }, game::setVibration,
                facePlayers, game::setFacePlayers,
                onHowToPlay = { showRules = true },
                onBack = { showSettings = false },
            )
        } else if (now == null) {
            HomeScreen(
                canResume, game::resume, game::start,
                onHowToPlay = { showRules = true },
                onSettings = { showSettings = true },
            )
        } else {
            BackHandler(onBack = game::leave)
            FullScreen()
            val facePlayers by game.facePlayers.collectAsStateWithLifecycle()
            val actions = remember {
                GameActions(game::onRoll, game::onSelect, game::onPick, game::leave) { showRules = true }
            }
            GameScreen(now, rememberFold(), facePlayers, actions)
            now.places?.let { ResultDialog(it, game::playAgain, game::leave) }
        }
        if (showRules) RulesDialog(now?.rules ?: rules) { showRules = false }
    }

    /** While a game is on: hide the system bars, and keep the screen on for players sharing one device. */
    @Composable
    private fun FullScreen() {
        val bars = remember { WindowCompat.getInsetsController(window, window.decorView) }
        // Again each time the window comes back to the front, in case the system brought the bars back meanwhile.
        val focused = LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(focused) { if (focused) bars.hide(WindowInsetsCompat.Type.systemBars()) }
        DisposableEffect(Unit) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onDispose {
                bars.show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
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
                start = (if (horizontal) it.bounds.top else it.bounds.left) / density.toDouble(),
                end = (if (horizontal) it.bounds.bottom else it.bounds.right) / density.toDouble(),
            )
        }
    }
}
