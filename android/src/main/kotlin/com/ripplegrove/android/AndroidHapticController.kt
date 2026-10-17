package com.ripplegrove.android

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.ripplegrove.core.HapticFeedbackController

/**
 * Responsible Android haptic feedback implementation supporting API 26 through API 36+.
 */
class AndroidHapticController(context: Context) : HapticFeedbackController {

    override var isEnabled: Boolean = true

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    override fun performRingTick() {
        if (!isEnabled) return
        vibrateSafe(12L, 55)
    }

    override fun performChannelConnected() {
        if (!isEnabled) return
        vibrateSafe(24L, 110)
    }

    override fun performLevelVictory() {
        if (!isEnabled) return
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            val timings = longArrayOf(0L, 28L, 45L, 40L)
            val amplitudes = intArrayOf(0, 120, 0, 175)
            v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } catch (_: Exception) {
        }
    }

    private fun vibrateSafe(durationMs: Long, amplitude: Int) {
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        } catch (_: Exception) {
        }
    }
}
