package app.senda.launcher.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.senda.launcher.data.HapticLevel

/**
 * Drives the vibration motor directly instead of going through the view's haptic feedback, which
 * many phones mute or make very weak. Ticks are used while scrubbing letters, clicks for actions.
 */
class Haptics(context: Context, private val level: HapticLevel) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    /** Light, crisp tick: letter changes on the rail. */
    fun tick() = play(light = true)

    /** Firmer click: long-press, opening a menu. */
    fun click() = play(light = false)

    private fun play(light: Boolean) {
        val vibrator = vibrator ?: return
        if (level == HapticLevel.Off || !vibrator.hasVibrator()) return
        runCatching {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK,
                )
            ) {
                val scale = when (level) {
                    HapticLevel.Soft -> 0.35f
                    HapticLevel.Medium -> 0.7f
                    else -> 1f
                }
                VibrationEffect.startComposition().addPrimitive(
                    if (light) VibrationEffect.Composition.PRIMITIVE_TICK else VibrationEffect.Composition.PRIMITIVE_CLICK,
                    scale,
                ).compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(
                    when {
                        light && level == HapticLevel.Strong -> VibrationEffect.EFFECT_CLICK
                        light -> VibrationEffect.EFFECT_TICK
                        level == HapticLevel.Strong -> VibrationEffect.EFFECT_HEAVY_CLICK
                        else -> VibrationEffect.EFFECT_CLICK
                    }
                )
            } else {
                val amplitude = when (level) {
                    HapticLevel.Soft -> 60
                    HapticLevel.Medium -> 140
                    else -> 255
                }
                VibrationEffect.createOneShot(if (light) 8L else 18L, amplitude)
            }
            vibrator.vibrate(effect)
        }
    }
}

val LocalHaptics = compositionLocalOf<Haptics?> { null }

@Composable
fun rememberHaptics(level: HapticLevel): Haptics {
    val context = LocalContext.current
    return remember(context, level) { Haptics(context, level) }
}
