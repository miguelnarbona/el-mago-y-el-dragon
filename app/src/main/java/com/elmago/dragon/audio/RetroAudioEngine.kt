package com.elmago.dragon.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class RetroAudioEngine {

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050
    var soundEnabled: Boolean = true

    enum class WaveType { SQUARE, TRIANGLE, NOISE }

    fun playJump() = playTone(260.0, 520.0, 110, WaveType.SQUARE, 0.22)
    fun playDash() = playTone(480.0, 160.0, 95, WaveType.NOISE, 0.20)
    fun playBasicBolt() = playTone(680.0, 310.0, 85, WaveType.SQUARE, 0.20)
    fun playArcaneBlast() = playTone(520.0, 110.0, 220, WaveType.TRIANGLE, 0.32)
    fun playShield() = playTone(320.0, 440.0, 120, WaveType.TRIANGLE, 0.20)
    fun playHitEnemy() = playTone(190.0, 95.0, 90, WaveType.NOISE, 0.25)
    fun playPlayerHurt() = playTone(220.0, 75.0, 210, WaveType.SQUARE, 0.30)
    fun playSecretFound() {
        if (!soundEnabled) return
        executor.execute {
            val notes = listOf(440.0, 554.37, 659.25, 880.0)
            notes.forEach { freq ->
                playBlocking(freq, freq * 1.03, 95, WaveType.SQUARE, 0.24)
            }
        }
    }
    fun playDragonRoar() = playTone(135.0, 52.0, 460, WaveType.NOISE, 0.38)
    fun playVictory() {
        if (!soundEnabled) return
        executor.execute {
            val melody = listOf(523.25 to 120, 659.25 to 120, 783.99 to 140, 1046.5 to 300)
            melody.forEach { (f, d) ->
                playBlocking(f, f, d, WaveType.TRIANGLE, 0.28)
            }
        }
    }

    private fun playTone(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        wave: WaveType,
        volume: Double
    ) {
        if (!soundEnabled) return
        executor.execute {
            playBlocking(startFreq, endFreq, durationMs, wave, volume)
        }
    }

    private fun playBlocking(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        wave: WaveType,
        volume: Double
    ) {
        val totalSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        var phase = 0.0

        for (i in 0 until totalSamples) {
            val progress = i.toDouble() / totalSamples
            val freq = startFreq + (endFreq - startFreq) * progress
            val envelope = (1.0 - progress).coerceIn(0.0, 1.0)
            phase += 2.0 * PI * freq / sampleRate
            val raw = when (wave) {
                WaveType.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
                WaveType.TRIANGLE -> 2.0 * kotlin.math.abs(2.0 * ((phase / (2.0 * PI)) % 1.0) - 1.0) - 1.0
                WaveType.NOISE -> Random.nextDouble(-1.0, 1.0)
            }
            buffer[i] = (raw * envelope * volume * Short.MAX_VALUE).toInt()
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
            Thread.sleep(durationMs.toLong() + 10L)
            track.stop()
            track.release()
        } catch (_: Exception) {
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
