package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

enum class MicErrorReason {
    INIT_FAILED,
    NOT_FOUND,
    START_FAILED
}

sealed class MicStatus {
    data object Idle : MicStatus()
    data object Listening : MicStatus()
    data object PermissionRequired : MicStatus()
    data class Error(val reason: MicErrorReason) : MicStatus()
}

class MicrophonePitchEngine {
    private val sampleRate = 44100
    private val frameSize = 2048
    private val hopSize = 1024

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val detector = YinPitchDetector(sampleRate = sampleRate, frameSize = frameSize)

    private var audioRecord: AudioRecord? = null
    private var captureJob: Job? = null

    @Volatile var noiseGateDb: Float = -46f
    @Volatile var confidenceThreshold: Float = 0.78f
    @Volatile var targetChordMidis: List<Int> = emptyList()

    private val _micStatus = MutableStateFlow<MicStatus>(MicStatus.Idle)
    val micStatus: StateFlow<MicStatus> = _micStatus.asStateFlow()

    private val _pitchFrame = MutableStateFlow(PitchFrame())
    val pitchFrame: StateFlow<PitchFrame> = _pitchFrame.asStateFlow()

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    private val calibrationSamplesDb = mutableListOf<Float>()

    @SuppressLint("MissingPermission")
    fun start() {
        if (captureJob?.isActive == true) return

        val minBufBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes <= 0) {
            _micStatus.value = MicStatus.Error(MicErrorReason.INIT_FAILED)
            return
        }

        val bufferSizeBytes = max(minBufBytes * 2, frameSize * 2 * 2)
        val recorder = try {
            createAudioRecord(bufferSizeBytes)
        } catch (_: SecurityException) {
            _micStatus.value = MicStatus.PermissionRequired
            return
        } catch (_: Throwable) {
            null
        }

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            _micStatus.value = MicStatus.Error(MicErrorReason.NOT_FOUND)
            return
        }

        audioRecord = recorder
        try {
            recorder.startRecording()
        } catch (_: SecurityException) {
            recorder.release()
            audioRecord = null
            _micStatus.value = MicStatus.PermissionRequired
            return
        } catch (_: Throwable) {
            recorder.release()
            audioRecord = null
            _micStatus.value = MicStatus.Error(MicErrorReason.START_FAILED)
            return
        }

        _micStatus.value = MicStatus.Listening
        captureJob = scope.launch {
            val ringBuffer = ShortArray(frameSize)
            val readChunk = ShortArray(hopSize)
            var filled = false

            while (isActive) {
                val read = recorder.read(readChunk, 0, hopSize)
                if (read <= 0) continue

                // Slide ring buffer left by `read` and append new samples
                val shift = minOf(read, frameSize)
                if (shift < frameSize) {
                    System.arraycopy(ringBuffer, shift, ringBuffer, 0, frameSize - shift)
                    System.arraycopy(readChunk, 0, ringBuffer, frameSize - shift, shift)
                } else {
                    System.arraycopy(readChunk, read - frameSize, ringBuffer, 0, frameSize)
                }

                if (!filled) {
                    filled = true
                    continue
                }

                val frame = detector.analyze(
                    pcmShorts = ringBuffer,
                    length = frameSize,
                    noiseGateDb = noiseGateDb,
                    confidenceThreshold = confidenceThreshold,
                    targetChordMidis = targetChordMidis
                )
                _pitchFrame.value = frame

                if (_isCalibrating.value) {
                    synchronized(calibrationSamplesDb) {
                        calibrationSamplesDb.add(frame.dbFs)
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(bufferSizeBytes: Int): AudioRecord {
        val primary = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSizeBytes
        )
        if (primary.state == AudioRecord.STATE_INITIALIZED) return primary
        primary.release()
        return AudioRecord(
            MediaRecorder.AudioSource.DEFAULT,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSizeBytes
        )
    }

    fun stop() {
        captureJob?.cancel()
        captureJob = null
        try {
            audioRecord?.stop()
        } catch (_: Throwable) {
        }
        try {
            audioRecord?.release()
        } catch (_: Throwable) {
        }
        audioRecord = null
        if (_micStatus.value is MicStatus.Listening) {
            _micStatus.value = MicStatus.Idle
        }
        _pitchFrame.value = PitchFrame()
    }

    fun beginCalibration() {
        synchronized(calibrationSamplesDb) {
            calibrationSamplesDb.clear()
        }
        _isCalibrating.value = true
    }

    fun finishCalibration(): Float {
        _isCalibrating.value = false
        val samples = synchronized(calibrationSamplesDb) { calibrationSamplesDb.toList() }
        if (samples.isEmpty()) return noiseGateDb
        val sorted = samples.sorted()
        // Use 85th percentile ambient noise + 7 dB headroom
        val ambient85 = sorted[(sorted.size * 0.85f).toInt().coerceIn(0, sorted.lastIndex)]
        val calibrated = (ambient85 + 7f).coerceIn(-62f, -18f)
        noiseGateDb = calibrated
        return calibrated
    }

    fun markPermissionDenied() {
        stop()
        _micStatus.value = MicStatus.PermissionRequired
    }
}
