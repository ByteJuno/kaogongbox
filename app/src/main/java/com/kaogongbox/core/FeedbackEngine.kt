package com.kaogongbox.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Provides gentle synthesized audio chimes and crisp tactile haptic feedback
 * shared by all mini-games inside KaoGongBox.
 */
object FeedbackEngine {
    private const val SAMPLE_RATE = 44100

    private var vibrator: Vibrator? = null
    private var audioExecutor: ExecutorService? = null

    private var tapPcm: ShortArray = ShortArray(0)
    private var errorPcm: ShortArray = ShortArray(0)
    private var hintPcm: ShortArray = ShortArray(0)
    private var completePcm: ShortArray = ShortArray(0)
    private var matchChimePcms: List<ShortArray> = emptyList()

    fun init(context: Context) {
        if (audioExecutor != null) return
        val appContext = context.applicationContext
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        audioExecutor = Executors.newSingleThreadExecutor()

        // Pre-synthesize compact, gentle marimba/bell buffers on startup
        tapPcm = synthesizeTone(freqHz = 520.0, durationMs = 35, amplitude = 0.16, decay = 14.0)
        val pentatonic = listOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5)
        matchChimePcms = pentatonic.map { freq ->
            synthesizeTone(freqHz = freq, durationMs = 115, amplitude = 0.22, decay = 8.5, harmonicGain = 0.25)
        }
        errorPcm = concatPcm(
            synthesizeTone(freqHz = 210.0, durationMs = 50, amplitude = 0.20, decay = 11.0),
            synthesizeTone(freqHz = 165.0, durationMs = 60, amplitude = 0.18, decay = 11.0)
        )
        hintPcm = concatPcm(
            synthesizeTone(freqHz = 783.99, durationMs = 55, amplitude = 0.18, decay = 10.0, harmonicGain = 0.2),
            synthesizeTone(freqHz = 987.77, durationMs = 70, amplitude = 0.20, decay = 9.0, harmonicGain = 0.2)
        )
        completePcm = concatPcm(
            synthesizeTone(freqHz = 523.25, durationMs = 60, amplitude = 0.20, decay = 8.0, harmonicGain = 0.25),
            synthesizeTone(freqHz = 659.25, durationMs = 60, amplitude = 0.20, decay = 8.0, harmonicGain = 0.25),
            synthesizeTone(freqHz = 783.99, durationMs = 60, amplitude = 0.21, decay = 8.0, harmonicGain = 0.25),
            synthesizeTone(freqHz = 1046.50, durationMs = 110, amplitude = 0.24, decay = 6.5, harmonicGain = 0.30)
        )
    }

    fun tap() {
        val settings = BoxStorage.feedbackSettings
        if (settings.hapticEnabled) {
            vibrateOneShot(12L, 65)
        }
        if (settings.soundEnabled) {
            playPcm(tapPcm)
        }
    }

    fun matchSuccess(combo: Int) {
        val settings = BoxStorage.feedbackSettings
        if (settings.hapticEnabled) {
            vibrateOneShot(18L, 110)
        }
        if (settings.soundEnabled && matchChimePcms.isNotEmpty()) {
            val idx = (combo - 1).coerceIn(0, matchChimePcms.lastIndex)
            playPcm(matchChimePcms[idx])
        }
    }

    fun matchError() {
        val settings = BoxStorage.feedbackSettings
        if (settings.hapticEnabled) {
            vibrateWaveform(longArrayOf(0L, 25L, 40L, 25L), intArrayOf(0, 140, 0, 110))
        }
        if (settings.soundEnabled) {
            playPcm(errorPcm)
        }
    }

    fun hint() {
        val settings = BoxStorage.feedbackSettings
        if (settings.hapticEnabled) {
            vibrateOneShot(15L, 85)
        }
        if (settings.soundEnabled) {
            playPcm(hintPcm)
        }
    }

    fun roundComplete() {
        val settings = BoxStorage.feedbackSettings
        if (settings.hapticEnabled) {
            vibrateWaveform(longArrayOf(0L, 18L, 45L, 22L, 45L, 35L), intArrayOf(0, 110, 0, 140, 0, 175))
        }
        if (settings.soundEnabled) {
            playPcm(completePcm)
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    private fun playPcm(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        val executor = audioExecutor ?: return
        executor.execute {
            runCatching {
                val byteCount = pcm.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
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
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(byteCount, minBuf))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                try {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val sleepMs = (pcm.size * 1000L / SAMPLE_RATE) + 25L
                    Thread.sleep(sleepMs)
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    private fun synthesizeTone(
        freqHz: Double,
        durationMs: Int,
        amplitude: Double,
        decay: Double,
        harmonicGain: Double = 0.15
    ): ShortArray {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(sampleCount)
        val attackSamples = (SAMPLE_RATE * 0.004).toInt().coerceAtLeast(1)
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / sampleCount
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val envelope = attack * exp(-decay * progress)
            val fundamental = sin(2.0 * PI * freqHz * t)
            val harmonic = harmonicGain * sin(2.0 * PI * freqHz * 2.0 * t)
            val sample = ((fundamental + harmonic) / (1.0 + harmonicGain)) * amplitude * envelope
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun concatPcm(vararg chunks: ShortArray): ShortArray {
        val total = chunks.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (chunk in chunks) {
            chunk.copyInto(result, offset)
            offset += chunk.size
        }
        return result
    }
}
