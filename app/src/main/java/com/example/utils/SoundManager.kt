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
        set(value) {
            field = value
            if (!value) pauseGameMusic()
        }

    @Volatile private var jumpSoundId: Int = 0
    @Volatile private var scoreSoundId: Int = 0
    @Volatile private var deathSoundId: Int = 0
    @Volatile private var clickSoundId: Int = 0
    @Volatile private var reviveSoundId: Int = 0
    @Volatile private var introSoundId: Int = 0
    @Volatile private var musicSoundId: Int = 0
    @Volatile private var musicLoaded: Boolean = false
    @Volatile private var musicStreamId: Int = 0
    @Volatile private var pendingMusicPlay: Boolean = false
    @Volatile private var introLoaded: Boolean = false
    @Volatile private var pendingIntroPlay: Boolean = false
    @Volatile private var isReleased: Boolean = false

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status != 0) return@setOnLoadCompleteListener
            if (sampleId == introSoundId) {
                introLoaded = true
                if (pendingIntroPlay) {
                    pendingIntroPlay = false
                    play(introSoundId, 0.85f)
                }
            } else if (sampleId == musicSoundId) {
                musicLoaded = true
                if (pendingMusicPlay) startMusicLoop()
            }
        }

        scope.launch {
            if (isReleased) return@launch
            try {
                val cacheDir = appContext.cacheDir
                val jumpFile = writeWavFile(cacheDir, "sfx_jump_v1.wav", synthesizeJump())
                val scoreFile = writeWavFile(cacheDir, "sfx_score_v1.wav", synthesizeScore())
                val deathFile = writeWavFile(cacheDir, "sfx_death_v2.wav", synthesizeDeath())
                val clickFile = writeWavFile(cacheDir, "sfx_click_v1.wav", synthesizeClick())
                val reviveFile = writeWavFile(cacheDir, "sfx_revive_v1.wav", synthesizeRevive())
                val introFile = writeWavFile(cacheDir, "sfx_intro_v2.wav", synthesizeIntro())
                val musicFile = writeWavFile(cacheDir, "bgm_arcade_v1.wav", synthesizeGameMusic())

                if (!isReleased) {
                    introSoundId = soundPool.load(introFile.absolutePath, 1)
                    musicSoundId = soundPool.load(musicFile.absolutePath, 1)
                    jumpSoundId = soundPool.load(jumpFile.absolutePath, 1)
                    scoreSoundId = soundPool.load(scoreFile.absolutePath, 1)
                    deathSoundId = soundPool.load(deathFile.absolutePath, 1)
                    clickSoundId = soundPool.load(clickFile.absolutePath, 1)
                    reviveSoundId = soundPool.load(reviveFile.absolutePath, 1)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun playIntro() {
        if (!isSoundEnabled || isReleased) return
        if (introLoaded && introSoundId != 0) {
            play(introSoundId, 0.85f)
        } else {
            pendingIntroPlay = true
        }
    }

    /** Starts the original, seamless arcade music when a run begins. */
    fun startGameMusic() {
        if (!isSoundEnabled || isReleased || musicStreamId != 0) return
        if (musicLoaded && musicSoundId != 0) {
            startMusicLoop()
        } else {
            pendingMusicPlay = true
        }
    }

    private fun startMusicLoop() {
        if (!isSoundEnabled || isReleased || musicSoundId == 0 || musicStreamId != 0) return
        pendingMusicPlay = false
        try {
            musicStreamId = soundPool.play(musicSoundId, 0.28f, 0.28f, 0, -1, 1.0f)
        } catch (_: Exception) {
            musicStreamId = 0
        }
    }

    fun pauseGameMusic() {
        pendingMusicPlay = false
        val stream = musicStreamId
        musicStreamId = 0
        if (stream != 0) {
            try { soundPool.stop(stream) } catch (_: Exception) {}
        }
    }

    fun playJump() = play(jumpSoundId, 0.7f)
    fun playScore() = play(scoreSoundId, 0.8f)
    fun playDeath() = play(deathSoundId, 1.0f)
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
        pendingIntroPlay = false
        pendingMusicPlay = false
        musicStreamId = 0
        try {
            soundPool.release()
        } catch (_: Exception) {
        }
    }

    private fun synthesizeIntro(): ShortArray {
        val sampleRate = SAMPLE_RATE
        val durationSec = 1.75
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        var riserPhase = 0.0
        var chordP1 = 0.0
        var chordP2 = 0.0
        var chordP3 = 0.0
        var chordP4 = 0.0
        val rng = Random(77)

        for (i in 0 until count) {
            val t = i.toDouble() / count
            var mix = 0.0

            // Stage 1: Warp energy riser (0.0 -> 0.42)
            if (t < 0.44) {
                val rt = t / 0.44
                val freq = 85.0 + 480.0 * (rt * rt)
                riserPhase += 2.0 * PI * freq / sampleRate
                val airNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.18 * rt
                val env = rt * (1.0 - if (rt > 0.85) (rt - 0.85) / 0.15 else 0.0)
                mix += (sin(riserPhase) * 0.65 + sin(riserPhase * 1.5) * 0.25 + airNoise) * env
            }

            // Stage 2 & 3: Impact + shimmering neon synth chord (0.38 -> 1.0)
            if (t >= 0.38) {
                val ct = (t - 0.38) / 0.62
                // Laser sweep shimmer
                val sweepFreq = 1200.0 * exp(-ct * 4.0) + 261.63
                chordP1 += 2.0 * PI * 261.63 / sampleRate // C4
                chordP2 += 2.0 * PI * 392.00 / sampleRate // G4
                chordP3 += 2.0 * PI * 523.25 / sampleRate // C5
                chordP4 += 2.0 * PI * sweepFreq / sampleRate

                val attack = (ct / 0.05).coerceIn(0.0, 1.0)
                val decay = exp(-ct * 2.4)
                val chord = (sin(chordP1) * 0.30 +
                    sin(chordP2) * 0.25 +
                    sin(chordP3) * 0.28 +
                    sin(chordP4) * 0.22) * attack * decay
                mix += chord
            }

            samples[i] = (mix * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
    }

    /**
     * Eight-second electronic arcade bed. Notes and pulse grid are periodic so
     * SoundPool can loop it continuously without a musical restart.
     */
    private fun synthesizeGameMusic(): ShortArray {
        val sampleRate = SAMPLE_RATE
        val durationSec = 8.0
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        var bassPhase = 0.0
        var pad1 = 0.0
        var pad2 = 0.0
        var pad3 = 0.0
        var arpPhase = 0.0
        val bassHz = 55.0
        val padHz1 = 110.0
        val padHz2 = 165.0
        val padHz3 = 220.0
        val arpNotes = doubleArrayOf(440.0, 523.25, 659.25, 523.25, 392.0, 493.88, 587.33, 493.88)

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val beat = (t % 1.0)
            val step = ((t * 2.0).toInt() % arpNotes.size)
            bassPhase += 2.0 * PI * bassHz / sampleRate
            pad1 += 2.0 * PI * padHz1 / sampleRate
            pad2 += 2.0 * PI * padHz2 / sampleRate
            pad3 += 2.0 * PI * padHz3 / sampleRate
            arpPhase += 2.0 * PI * arpNotes[step] / sampleRate

            val bassPulse = exp(-beat * 3.0)
            val pad = sin(pad1) * 0.22 + sin(pad2) * 0.14 + sin(pad3) * 0.10
            val bass = sin(bassPhase) * bassPulse * 0.30
            val arpEnvelope = exp(-((t * 2.0) % 1.0) * 4.5)
            val arp = sin(arpPhase) * arpEnvelope * 0.12
            val shimmer = sin(2.0 * PI * 880.0 * t) * 0.025
            val fade = minOf(1.0, t / 0.12, (durationSec - t) / 0.12).coerceAtLeast(0.0)
            val mix = (pad + bass + arp + shimmer) * fade
            samples[i] = (mix * 10500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return samples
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
        val durationSec = 0.62
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        var lowPhase = 0.0
        var metalPhase = 0.0
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val lowFreq = 145.0 * exp(-t * 3.2) + 38.0
            val metalFreq = 920.0 * exp(-t * 5.0) + 115.0
            lowPhase += 2.0 * PI * lowFreq / sampleRate
            metalPhase += 2.0 * PI * metalFreq / sampleRate
            val impact = if (t < 0.075) (1.0 - t / 0.075) else 0.0
            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 7.0)
            val thud = sin(lowPhase) * exp(-t * 3.8) * 0.72
            val metallic = (sin(metalPhase) * 0.22 + noise * 0.48) * exp(-t * 4.6)
            val mix = thud + metallic + noise * impact * 0.8
            samples[i] = (mix * 27000.0).toInt().coerceIn(-32767, 32767).toShort()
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
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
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
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(SAMPLE_RATE)
            putInt(byteRate)
            putShort(2)
            putShort(16)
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
