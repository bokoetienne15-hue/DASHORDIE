package com.example.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency arcade sound effects synthesized at startup into WAV cache files
 * and played via SoundPool (zero external assets required, works offline).
 */
class SoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    @Volatile var isSoundEnabled: Boolean = true

    @Volatile private var jumpSoundId: Int = 0
    @Volatile private var scoreSoundId: Int = 0
    @Volatile private var deathSoundId: Int = 0
    @Volatile private var clickSoundId: Int = 0
    @Volatile private var reviveSoundId: Int = 0
    @Volatile private var isReleased: Boolean = false

    init {
        scope.launch {
            if (isReleased) return@launch
            try {
                val cacheDir = appContext.cacheDir
                val jumpFile = writeWavFile(cacheDir, "sfx_jump_v1.wav", synthesizeJump())
                val scoreFile = writeWavFile(cacheDir, "sfx_score_v1.wav", synthesizeScore())
                val deathFile = writeWavFile(cacheDir, "sfx_death_v1.wav", synthesizeDeath())
                val clickFile = writeWavFile(cacheDir, "sfx_click_v1.wav", synthesizeClick())
                val reviveFile = writeWavFile(cacheDir, "sfx_revive_v1.wav", synthesizeRevive())

                if (!isReleased) {
                    jumpSoundId = soundPool.load(jumpFile.absolutePath, 1)
                    scoreSoundId = soundPool.load(scoreFile.absolutePath, 1)
                    deathSoundId = soundPool.load(deathFile.absolutePath, 1)
                    clickSoundId = soundPool.load(clickFile.absolutePath, 1)
                    reviveSoundId = soundPool.load(reviveFile.absolutePath, 1)
                }
            } catch (_: Exception) {
                // Fail silently if cache storage is unavailable
            }
        }
    }

    fun playJump() = play(jumpSoundId, 0.7f)
    fun playScore() = play(scoreSoundId, 0.8f)
    fun playDeath() = play(deathSoundId, 0.9f)
    fun playClick() = play(clickSoundId, 0.55f)
    fun playRevive() = play(reviveSoundId, 0.85f)

    private fun play(soundId: Int, volume: Float) {
        if (!isSoundEnabled || isReleased || soundId == 0) return
        try {
            soundPool.play(soundId, volume, volume, 1, 0, 1.0f)
        } catch (_: Exception) {
        }
    }

    fun release() {
        isReleased = true
        try {
            soundPool.release()
        } catch (_: Exception) {
        }
    }

    private fun synthesizeJump(): ShortArray {
        val sampleRate = SAMPLE_RATE
        val durationSec = 0.11
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 260.0 + 420.0 * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 5.0) * (1.0 - t)
            val wave = sin(phase) * 0.75 + sin(phase * 2.0) * 0.25
            samples[i] = (wave * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun synthesizeScore(): ShortArray {
        val sampleRate = SAMPLE_RATE
        val durationSec = 0.18
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = if (t < 0.42) 880.0 else 1318.5
            phase += 2.0 * PI * freq / sampleRate
            val localT = if (t < 0.42) t / 0.42 else (t - 0.42) / 0.58
            val env = exp(-localT * 4.5)
            val wave = sin(phase) * 0.85 + sin(phase * 2.0) * 0.15
            samples[i] = (wave * env * 23000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun synthesizeDeath(): ShortArray {
        val sampleRate = SAMPLE_RATE
        val durationSec = 0.38
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 210.0 * exp(-t * 2.5) + 42.0
            phase += 2.0 * PI * freq / sampleRate
            val bass = sin(phase)
            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 6.0)
            val env = exp(-t * 4.2)
            val mix = (bass * 0.6 + noise * 0.55) * env
            samples[i] = (mix * 25000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun synthesizeClick(): ShortArray {
        val sampleRate = SAMPLE_RATE
        val durationSec = 0.045
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 950.0 - 350.0 * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 8.0)
            samples[i] = (sin(phase) * env * 18000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun synthesizeRevive(): ShortArray {
        val sampleRate = SAMPLE_RATE
        val durationSec = 0.34
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50) // C5, E5, G5, C6
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val noteIndex = (t * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val noteT = (t * notes.size) - noteIndex
            phase += 2.0 * PI * notes[noteIndex] / sampleRate
            val env = exp(-noteT * 3.5) * (1.0 - t * 0.25)
            val wave = sin(phase) * 0.8 + sin(phase * 2.0) * 0.2
            samples[i] = (wave * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    private fun writeWavFile(dir: File, fileName: String, samples: ShortArray): File {
        val file = File(dir, fileName)
        if (file.exists() && file.length() > 44) return file

        val dataSize = samples.size * 2
        val byteRate = SAMPLE_RATE * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // NumChannels = 1 (Mono)
            putInt(SAMPLE_RATE)
            putInt(byteRate)
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBuffer = ByteArrayOutputStream(dataSize)
        val sampleBytes = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in samples) {
            sampleBytes.clear()
            sampleBytes.putShort(sample)
            pcmBuffer.write(sampleBytes.array())
        }

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBuffer.toByteArray())
        }
        return file
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
