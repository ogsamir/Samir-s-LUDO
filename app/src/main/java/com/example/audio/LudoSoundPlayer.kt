package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class LudoSoundPlayer {
    @Volatile
    var enabled: Boolean = true

    suspend fun playDiceRoll() = playToneSequence(
        listOf(
            ToneNote(freqHz = 280.0, durationMs = 45, volume = 0.22f),
            ToneNote(freqHz = 360.0, durationMs = 40, volume = 0.20f),
            ToneNote(freqHz = 440.0, durationMs = 55, volume = 0.24f),
        )
    )

    suspend fun playStep() = playToneSequence(
        listOf(ToneNote(freqHz = 520.0, durationMs = 45, volume = 0.16f))
    )

    suspend fun playSix() = playToneSequence(
        listOf(
            ToneNote(freqHz = 523.25, durationMs = 80, volume = 0.24f),
            ToneNote(freqHz = 659.25, durationMs = 110, volume = 0.26f),
        )
    )

    suspend fun playCapture() = playToneSequence(
        listOf(
            ToneNote(freqHz = 392.0, durationMs = 70, volume = 0.25f),
            ToneNote(freqHz = 246.94, durationMs = 140, volume = 0.28f),
        )
    )

    suspend fun playHome() = playToneSequence(
        listOf(
            ToneNote(freqHz = 523.25, durationMs = 80, volume = 0.24f),
            ToneNote(freqHz = 659.25, durationMs = 80, volume = 0.25f),
            ToneNote(freqHz = 783.99, durationMs = 160, volume = 0.28f),
        )
    )

    suspend fun playWin() = playToneSequence(
        listOf(
            ToneNote(freqHz = 523.25, durationMs = 110, volume = 0.28f),
            ToneNote(freqHz = 659.25, durationMs = 110, volume = 0.28f),
            ToneNote(freqHz = 783.99, durationMs = 110, volume = 0.30f),
            ToneNote(freqHz = 1046.50, durationMs = 280, volume = 0.32f),
        )
    )

    private data class ToneNote(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Float,
    )

    private suspend fun playToneSequence(notes: List<ToneNote>) {
        if (!enabled) return
        withContext(Dispatchers.Default) {
            runCatching {
                val sampleRate = 22050
                val totalSamples = notes.sumOf { (sampleRate * it.durationMs) / 1000 }
                val pcm = ShortArray(totalSamples)
                var cursor = 0
                for (note in notes) {
                    val count = (sampleRate * note.durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val attack = (i / (sampleRate * 0.005).coerceAtLeast(1.0)).coerceAtMost(1.0)
                        val decay = exp(-6.0 * i.toDouble() / count.coerceAtLeast(1))
                        val envelope = attack * decay
                        val wave = sin(2.0 * PI * note.freqHz * t) +
                            0.2 * sin(4.0 * PI * note.freqHz * t)
                        pcm[cursor++] = (wave * envelope * note.volume * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                }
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
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val playMs = (totalSamples * 1000L) / sampleRate + 60L
                Thread.sleep(playMs)
                track.stop()
                track.release()
            }
        }
    }
}
