package com.example.audio

import com.example.domain.model.MusicTheory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

data class PitchFrame(
    val frequencyHz: Double? = null,
    val detectedMidi: Int? = null,
    val noteName: String? = null,
    val cents: Float = 0f,
    val confidence: Float = 0f,
    val dbFs: Float = -90f,
    val vuLevel: Float = 0f,
    val isNoteActive: Boolean = false,
    val rmsEnergy: Float = 0f,
    val matchedChordMidis: Set<Int> = emptySet(),
    val timestampMs: Long = System.currentTimeMillis()
)

class YinPitchDetector(
    private val sampleRate: Int = 44100,
    private val frameSize: Int = 2048
) {
    private val halfFrame = frameSize / 2
    private val diffBuffer = FloatArray(halfFrame)
    private val cmndBuffer = FloatArray(halfFrame)
    private val floatSamples = FloatArray(frameSize)
    private val hannWindow = DoubleArray(frameSize) { i ->
        0.5 * (1.0 - cos((2.0 * PI * i) / (frameSize - 1)))
    }

    fun analyze(
        pcmShorts: ShortArray,
        length: Int,
        noiseGateDb: Float,
        confidenceThreshold: Float,
        targetChordMidis: List<Int> = emptyList()
    ): PitchFrame {
        val count = minOf(length, pcmShorts.size, frameSize)
        if (count < frameSize) {
            return PitchFrame()
        }

        var mean = 0.0
        for (i in 0 until count) {
            mean += pcmShorts[i] * (1.0 / 32768.0)
        }
        mean /= count

        var sumSq = 0.0
        for (i in 0 until count) {
            val v = (pcmShorts[i] * (1.0 / 32768.0)) - mean
            floatSamples[i] = v.toFloat()
            sumSq += v * v
        }

        val samples = floatSamples
        val rms = sqrt(sumSq / count).toFloat()
        val dbFs = if (rms > 1e-6f) (20.0 * log10(rms.toDouble())).toFloat().coerceIn(-90f, 0f) else -90f
        // Map [-65 dBFS .. -5 dBFS] -> [0f .. 1f]
        val vuLevel = ((dbFs + 65f) / 60f).coerceIn(0f, 1f)

        if (dbFs < noiseGateDb) {
            return PitchFrame(
                dbFs = dbFs,
                vuLevel = vuLevel,
                isNoteActive = false,
                rmsEnergy = rms
            )
        }

        val minLag = (sampleRate / 2100).coerceAtLeast(16) // ~2100 Hz (C7)
        val maxLag = (sampleRate / 52).coerceAtMost(halfFrame - 2) // ~52 Hz (G#1)

        // Step 1: YIN difference function
        diffBuffer[0] = 0f
        for (tau in 1..maxLag) {
            var sum = 0f
            for (j in 0 until halfFrame) {
                val delta = samples[j] - samples[j + tau]
                sum += delta * delta
            }
            diffBuffer[tau] = sum
        }

        // Step 2: Cumulative Mean Normalized Difference (CMNDF)
        cmndBuffer[0] = 1f
        var runningSum = 0f
        for (tau in 1..maxLag) {
            runningSum += diffBuffer[tau]
            cmndBuffer[tau] = if (runningSum > 1e-9f) {
                diffBuffer[tau] * tau / runningSum
            } else {
                1f
            }
        }

        // Step 3: Absolute threshold (confidenceThreshold 0.55..0.95 -> yinThreshold 0.40..0.08)
        val yinThreshold = (1.02f - confidenceThreshold).coerceIn(0.08f, 0.42f)
        var bestTau = -1
        var tau = minLag
        while (tau < maxLag) {
            if (cmndBuffer[tau] < yinThreshold) {
                while (tau + 1 < maxLag && cmndBuffer[tau + 1] < cmndBuffer[tau]) {
                    tau++
                }
                bestTau = tau
                break
            }
            tau++
        }

        // Check if target chord frequencies are simultaneously energized via Goertzel
        val detectedChordSet = if (targetChordMidis.size > 1) {
            detectSimultaneousChordNotes(samples, rms, targetChordMidis)
        } else {
            emptySet()
        }

        if (bestTau == -1) {
            return PitchFrame(
                dbFs = dbFs,
                vuLevel = vuLevel,
                isNoteActive = detectedChordSet.isNotEmpty(),
                rmsEnergy = rms,
                matchedChordMidis = detectedChordSet
            )
        }

        // Step 4: Parabolic interpolation for sub-sample accuracy
        val refinedTau = parabolicInterpolation(cmndBuffer, bestTau, minLag, maxLag)
        val frequency = sampleRate.toDouble() / refinedTau
        val confidence = (1f - cmndBuffer[bestTau]).coerceIn(0f, 1f)

        if (frequency < 48.0 || frequency > 2200.0 || confidence < (confidenceThreshold - 0.12f).coerceAtLeast(0.45f)) {
            return PitchFrame(
                dbFs = dbFs,
                vuLevel = vuLevel,
                confidence = confidence,
                isNoteActive = detectedChordSet.isNotEmpty(),
                rmsEnergy = rms,
                matchedChordMidis = detectedChordSet
            )
        }

        val midi = MusicTheory.frequencyToNearestMidi(frequency)
        val cents = MusicTheory.centsDeviation(frequency, midi)

        return PitchFrame(
            frequencyHz = frequency,
            detectedMidi = midi,
            noteName = MusicTheory.midiToNoteName(midi),
            cents = cents,
            confidence = confidence,
            dbFs = dbFs,
            vuLevel = vuLevel,
            isNoteActive = true,
            rmsEnergy = rms,
            matchedChordMidis = detectedChordSet
        )
    }

    private fun parabolicInterpolation(array: FloatArray, index: Int, minIdx: Int, maxIdx: Int): Double {
        if (index <= minIdx || index >= maxIdx) return index.toDouble()
        val s0 = array[index - 1]
        val s1 = array[index]
        val s2 = array[index + 1]
        val denom = 2f * (2f * s1 - s2 - s0)
        if (kotlin.math.abs(denom) < 1e-6f) return index.toDouble()
        val shift = (s0 - s2) / denom
        return index.toDouble() + shift.coerceIn(-0.5f, 0.5f).toDouble()
    }

    /**
     * Uses Goertzel single-bin DFT at each target note's fundamental frequency
     * to verify simultaneous multi-note chord hits on acoustic/digital pianos.
     */
    private fun detectSimultaneousChordNotes(
        samples: FloatArray,
        rms: Float,
        targetMidis: List<Int>
    ): Set<Int> {
        if (rms < 1e-4f || targetMidis.isEmpty()) return emptySet()
        val n = samples.size
        val totalEnergy = rms.toDouble() * rms.toDouble() * n
        val magnitudes = targetMidis.associateWith { midi ->
            val freq = MusicTheory.midiToFrequency(midi)
            goertzelPower(samples, freq)
        }
        val maxPower = magnitudes.values.maxOrNull() ?: 0.0
        if (maxPower <= 0.0) return emptySet()

        val matched = mutableSetOf<Int>()
        for ((midi, power) in magnitudes) {
            val ratioToTotal = power / max(totalEnergy, 1e-9)
            val ratioToPeak = power / maxPower
            if (ratioToTotal > 0.025 && ratioToPeak > 0.14) {
                matched += midi
            }
        }
        return matched
    }

    private fun goertzelPower(samples: FloatArray, targetFreq: Double): Double {
        val n = samples.size
        val k = (0.5 + (n * targetFreq) / sampleRate).toInt()
        val omega = (2.0 * PI * k) / n
        val coeff = 2.0 * cos(omega)
        var q0 = 0.0
        var q1 = 0.0
        var q2 = 0.0
        for (i in 0 until n) {
            q0 = coeff * q1 - q2 + (samples[i] * hannWindow[i])
            q2 = q1
            q1 = q0
        }
        val real = q1 - q2 * cos(omega)
        val imag = q2 * kotlin.math.sin(omega)
        return (real * real + imag * imag) / n
    }
}
