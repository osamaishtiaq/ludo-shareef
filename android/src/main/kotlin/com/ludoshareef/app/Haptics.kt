package com.ludoshareef.app

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.ludoshareef.core.Event

/** What each moment feels like: pause and buzz lengths in ms, starting with a pause, and a strength for each (0 to 255). */
enum class Haptic(val timings: LongArray, val strengths: IntArray) {
    DIE_LANDS(longArrayOf(0, 12), intArrayOf(0, 110)),
    SIX(longArrayOf(0, 25), intArrayOf(0, 200)),
    KILL(longArrayOf(0, 60, 70, 110), intArrayOf(0, 255, 0, 255)),
    BURNED(longArrayOf(0, 420), intArrayOf(0, 170)),
    HOME(longArrayOf(0, 20, 60, 30), intArrayOf(0, 120, 0, 200)),
    WIN(longArrayOf(0, 60, 80, 60, 80, 60, 120, 260), intArrayOf(0, 180, 0, 180, 0, 180, 0, 255)),
}

/** The vibration [event] earns, or null. Only moments that involve a person count. */
fun hapticFor(event: Event, isPerson: (Int) -> Boolean): Haptic? = when (event) {
    is Event.Rolled -> (if (event.value == 6) Haptic.SIX else Haptic.DIE_LANDS).takeIf { isPerson(event.player) }
    is Event.TurnBurned -> Haptic.BURNED.takeIf { isPerson(event.player) }
    is Event.Captured -> Haptic.KILL.takeIf { isPerson(event.by) || isPerson(event.player) }
    is Event.ReachedHome -> Haptic.HOME.takeIf { isPerson(event.player) }
    is Event.PlayerFinished -> Haptic.WIN.takeIf { event.place == 1 && isPerson(event.player) }
    else -> null
}

class HapticPlayer(context: Context) {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

    val isAvailable: Boolean get() = vibrator.hasVibrator()

    /** Played as touch feedback, so the phone's own touch vibration setting applies. */
    fun play(haptic: Haptic) {
        if (!isAvailable) return
        val effect = VibrationEffect.createWaveform(haptic.timings, haptic.strengths, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(
                effect,
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build(),
            )
        }
    }
}
