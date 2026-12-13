package com.elmago.dragon.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class RetroAudioEngine {
    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050
    var soundEnabled: Boolean = true

    enum class WaveType { SQUARE, TRIANGLE, SAWTOOTH, NOISE, PULSE_25 }

    fun playJump() = playSynth(240.0, 580.0, 115, WaveType.PULSE_25, 0.22, harmonicMix = 0.25)
    fun playDoubleJump() = playSynth(380.0, 820.0, 130, WaveType.TRIANGLE, 0.24, harmonicMix = 0.35)
    fun playDash() = playSynth(620.0, 140.0, 110, WaveType.NOISE, 0.22, harmonicMix = 0.20)
    fun playBasicBolt() = playSynth(760.0, 290.0, 85, WaveType.PULSE_25, 0.20, harmonicMix = 0.15)
    fun playFrostCast() = playSynth(1120.0, 480.0, 140, WaveType.TRIANGLE, 0.25, harmonicMix = 0.40)
    fun playLightningCast() = playSynth(980.0, 180.0, 165, WaveType.SAWTOOTH, 0.26, harmonicMix = 0.30)
    fun playArcaneBlast() = playSynth(540.0, 95.0, 240, WaveType.SAWTOOTH, 0.32, harmonicMix = 0.35)
    fun playShield() = playSynth(310.0, 490.0, 125, WaveType.TRIANGLE, 0.21, harmonicMix = 0.30)
    fun playParrySuccess() {
        playArpeggio(listOf(587.33, 880.0, 1174.66, 1760.0), 55, WaveType.PULSE_25, 0.28)
    }
    fun playComboMilestone() {
        playArpeggio(listOf(523.25, 659.25, 783.99), 50, WaveType.TRIANGLE, 0.22)
    }
    fun playHitEnemy() = playSynth(210.0, 85.0, 90, WaveType.NOISE, 0.25, harmonicMix = 0.15)
    fun playCriticalHit() = playSynth(420.0, 110.0, 135, WaveType.SAWTOOTH, 0.30, harmonicMix = 0.35)
    fun playPlayerHurt() = playSynth(210.0, 65.0, 230, WaveType.SAWTOOTH, 0.32, harmonicMix = 0.25)

    fun playSecretFound() {
        playArpeggio(listOf(440.0, 554.37, 659.25, 880.0, 1108.73), 85, WaveType.PULSE_25, 0.26)
    }

    fun playRelicFound() {
        playArpeggio(listOf(392.0, 493.88, 587.33, 783.99, 987.77, 1174.66), 80, WaveType.TRIANGLE, 0.30)
    }

    fun playDragonRoar() = playSynth(145.0, 44.0, 520, WaveType.NOISE, 0.40, harmonicMix = 0.45)

    fun playVictory() {
        playArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 783.99, 1046.50, 1318.51), 115, WaveType.PULSE_25, 0.30)
    }

    private fun playArpeggio(notes: List<Double>, noteDurationMs: Int, wave: WaveType, volume: Double) {
        if (!soundEnabled) return
        executor.execute {
            notes.forEach { freq ->
                playBlocking(freq, freq * 1.015, noteDurationMs, wave, volume, 0.28)
            }
        }
    }

    private fun playSynth(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        wave: WaveType,
        volume: Double,
        harmonicMix: Double = 0.2
    ) {
        if (!soundEnabled) return
        executor.execute {
            playBlocking(startFreq, endFreq, durationMs, wave, volume, harmonicMix)
        }
    }

    private fun sampleWave(phase: Double, wave: WaveType): Double {
        val norm = (phase / (2.0 * PI)) % 1.0
        return when (wave) {
            WaveType.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
            WaveType.PULSE_25 -> if (norm < 0.25) 1.0 else -1.0
            WaveType.TRIANGLE -> 2.0 * abs(2.0 * norm - 1.0) - 1.0
            WaveType.SAWTOOTH -> 2.0 * norm - 1.0
            WaveType.NOISE -> Random.nextDouble(-1.0, 1.0)
        }
    }

    private fun playBlocking(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        wave: WaveType,
        volume: Double,
        harmonicMix: Double
    ) {
        val totalSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        var phase = 0.0
        var subPhase = 0.0
        val delaySamples = (sampleRate * 0.035).toInt()

        for (i in 0 until totalSamples) {
            val progress = i.toDouble() / totalSamples
            val curved = progress.pow(0.85)
            val freq = startFreq + (endFreq - startFreq) * curved
            val attack = (i / (sampleRate * 0.008)).coerceIn(0.0, 1.0)
            val release = (1.0 - progress).pow(1.25).coerceIn(0.0, 1.0)
            val envelope = attack * release

            phase += 2.0 * PI * freq / sampleRate
            subPhase += 2.0 * PI * (freq * 0.5) / sampleRate

            val primary = sampleWave(phase, wave)
            val harmonic = sampleWave(subPhase, WaveType.TRIANGLE)
            var mixed = primary * (1.0 - harmonicMix) + harmonic * harmonicMix

            if (i > delaySamples) {
                val echo = buffer[i - delaySamples].toDouble() / Short.MAX_VALUE
                mixed += echo * 0.24
            }

            buffer[i] = (mixed * envelope * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 8L)
            track.stop()
            track.release()
        } catch (_: Exception) {
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
