package com.elmago.dragon.audio

import android.os.Build
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticFeedbackManager(context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    var enabled: Boolean = true

    fun pulseSpellCast() {
        vibrateOneShot(28L, 140)
    }

    fun pulseHeavySpell() {
        vibrateOneShot(55L, 220)
    }

    fun pulseDamageTaken() {
        vibrateWaveform(longArrayOf(0L, 45L, 35L, 75L), intArrayOf(0, 210, 0, 255))
    }

    fun pulseSecretDiscovered() {
        vibrateWaveform(longArrayOf(0L, 30L, 40L, 30L, 40L, 80L), intArrayOf(0, 130, 0, 170, 0, 240))
    }

    fun pulseDragonRoar() {
        vibrateWaveform(longArrayOf(0L, 90L, 40L, 130L, 40L, 160L), intArrayOf(0, 200, 80, 240, 100, 255))
    }

    fun pulseFatigueWarning() {
        vibrateOneShot(40L, 110)
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        } catch (_: Exception) {
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } catch (_: Exception) {
        }
    }
}
