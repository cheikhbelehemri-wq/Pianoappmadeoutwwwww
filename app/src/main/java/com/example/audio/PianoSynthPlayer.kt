package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.domain.model.MusicTheory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

class PianoSynthPlayer {
    private val sampleRate = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private data class ActiveVoice(
        val freqHz: Double,
        val durationSec: Double,
        var elapsedSamples: Int = 0,
        val amplitude: Float = 0.42f
    )

    private val voices = CopyOnWriteArrayList<ActiveVoice>()
    private var renderJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private fun ensureRunning() {
        if (renderJob?.isActive == true) return
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        audioTrack = track
        try {
            track.play()
        } catch (_: Throwable) {
            track.release()
            audioTrack = null
            return
        }

        val chunkFrames = 512
        val pcmBuffer = ShortArray(chunkFrames)
        val twoPi = 2.0 * PI

        renderJob = scope.launch {
            while (isActive) {
                if (voices.isEmpty()) {
                    pcmBuffer.fill(0)
                    try {
                        track.write(pcmBuffer, 0, chunkFrames)
                    } catch (_: Throwable) {
                        break
                    }
                    continue
                }

                val toRemove = mutableListOf<ActiveVoice>()
                for (i in 0 until chunkFrames) {
                    var mix = 0.0
                    for (voice in voices) {
                        val t = voice.elapsedSamples.toDouble() / sampleRate
                        if (t >= voice.durationSec) {
                            toRemove.add(voice)
                            continue
                        }
                        val attack = (t / 0.008).coerceIn(0.0, 1.0)
                        val releaseWindow = (voice.durationSec - t).coerceAtLeast(0.0)
                        val release = if (releaseWindow < 0.06) (releaseWindow / 0.06) else 1.0
                        val decay = exp(-t * 3.4)
                        val env = attack * decay * release

                        val phase = twoPi * voice.freqHz * t
                        // Warm piano harmonic profile (fundamental + 2nd + 3rd + subtle 4th)
                        val sample =
                            sin(phase) * 0.68 +
                                sin(phase * 2.0) * 0.22 +
                                sin(phase * 3.0) * 0.08 +
                                sin(phase * 4.0) * 0.02

                        mix += sample * env * voice.amplitude
                        voice.elapsedSamples++
                    }
                    if (toRemove.isNotEmpty()) {
                        voices.removeAll(toRemove.toSet())
                        toRemove.clear()
                    }
                    val softClipped = tanh(mix)
                    pcmBuffer[i] = (softClipped * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
                }

                try {
                    track.write(pcmBuffer, 0, chunkFrames)
                } catch (_: Throwable) {
                    break
                }
            }
        }
    }

    fun playNote(midi: Int, durationMs: Long = 650L) {
        ensureRunning()
        voices.add(
            ActiveVoice(
                freqHz = MusicTheory.midiToFrequency(midi),
                durationSec = (durationMs / 1000.0).coerceIn(0.15, 3.0),
                amplitude = 0.48f
            )
        )
    }

    fun playChord(midis: List<Int>, durationMs: Long = 750L) {
        if (midis.isEmpty()) return
        ensureRunning()
        val amp = (0.52f / kotlin.math.sqrt(midis.size.toFloat())).coerceIn(0.20f, 0.48f)
        val dur = (durationMs / 1000.0).coerceIn(0.15, 3.0)
        midis.forEach { midi ->
            voices.add(
                ActiveVoice(
                    freqHz = MusicTheory.midiToFrequency(midi),
                    durationSec = dur,
                    amplitude = amp
                )
            )
        }
    }

    fun stopAll() {
        voices.clear()
    }

    fun release() {
        stopAll()
        renderJob?.cancel()
        renderJob = null
        try {
            audioTrack?.stop()
        } catch (_: Throwable) {
        }
        try {
            audioTrack?.release()
        } catch (_: Throwable) {
        }
        audioTrack = null
    }
}
