package com.example

import com.example.audio.YinPitchDetector
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.MusicTheory
import com.example.domain.model.Song
import com.example.domain.music.NoteParser
import com.example.domain.music.SongJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoteParserAndTheoryTest {
    @Test
    fun parseSequence_supportsSingleNotesAccidentalsAndChords() {
        val result = NoteParser.parseSequence("C4 D#4 Bb4 [C4,E4,G4]")
        assertTrue(result.invalidTokens.isEmpty())
        assertEquals(4, result.steps.size)
        assertEquals(listOf(60), result.steps[0].midiNotes) // C4
        assertEquals(listOf(63), result.steps[1].midiNotes) // D#4
        assertEquals(listOf(70), result.steps[2].midiNotes) // Bb4 -> A#4
        assertEquals(listOf(60, 64, 67), result.steps[3].midiNotes) // C major triad
    }

    @Test
    fun parseSequence_supportsExplicitLeftAndRightHandTags() {
        val result = NoteParser.parseSequence("[L:C3,G3|R:E4,G4] D#5")
        assertTrue(result.invalidTokens.isEmpty())
        assertEquals(2, result.steps.size)
        assertEquals(listOf(48, 55), result.steps[0].leftMidiNotes)
        assertEquals(listOf(64, 67), result.steps[0].rightMidiNotes)
        assertEquals(listOf(75), result.steps[1].rightMidiNotes)
        assertTrue(result.steps[1].leftMidiNotes.isEmpty())
    }

    @Test
    fun jsonCodec_roundTripsSong() {
        val parsed = NoteParser.parseSequence("E4 F4 [C4,E4,G4]").steps
        val original = Song(
            title = "اختبار",
            composer = "عازف",
            difficulty = DifficultyLevel.INTERMEDIATE,
            bpm = 100,
            steps = parsed
        )
        val json = SongJsonCodec.exportSingleSongToJson(original)
        val imported = SongJsonCodec.importSongsFromJson(json).getOrThrow()
        assertEquals(1, imported.size)
        assertEquals("اختبار", imported[0].title)
        assertEquals(DifficultyLevel.INTERMEDIATE, imported[0].difficulty)
        assertEquals(3, imported[0].steps.size)
    }

    @Test
    fun yinDetector_detectsA4AndC4WithLowCentsError() {
        val sampleRate = 44100
        val frameSize = 2048
        val detector = YinPitchDetector(sampleRate = sampleRate, frameSize = frameSize)

        fun generateSine(freqHz: Double): ShortArray {
            return ShortArray(frameSize) { i ->
                val t = i.toDouble() / sampleRate
                val s = sin(2.0 * PI * freqHz * t) * 0.55 +
                    sin(2.0 * PI * freqHz * 2.0 * t) * 0.18
                (s * 26000.0).toInt().coerceIn(-32767, 32767).toShort()
            }
        }

        val a4Frame = detector.analyze(generateSine(440.0), frameSize, noiseGateDb = -55f, confidenceThreshold = 0.78f)
        assertTrue(a4Frame.isNoteActive)
        assertEquals(69, a4Frame.detectedMidi)
        assertEquals("A4", a4Frame.noteName)
        assertNotNull(a4Frame.frequencyHz)
        assertTrue(abs(a4Frame.cents) < 10f)

        val c4Freq = MusicTheory.midiToFrequency(60)
        val c4Frame = detector.analyze(generateSine(c4Freq), frameSize, noiseGateDb = -55f, confidenceThreshold = 0.78f)
        assertTrue(c4Frame.isNoteActive)
        assertEquals(60, c4Frame.detectedMidi)
        assertEquals("C4", c4Frame.noteName)
    }

    @Test
    fun yinDetector_detectsSimultaneousChordNotes() {
        val sampleRate = 44100
        val frameSize = 2048
        val detector = YinPitchDetector(sampleRate = sampleRate, frameSize = frameSize)
        val targetMidis = listOf(60, 64, 67) // C4, E4, G4
        val chordPcm = ShortArray(frameSize) { i ->
            val t = i.toDouble() / sampleRate
            val sum = targetMidis.sumOf { midi ->
                sin(2.0 * PI * MusicTheory.midiToFrequency(midi) * t)
            } / targetMidis.size
            (sum * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }

        val frame = detector.analyze(
            pcmShorts = chordPcm,
            length = frameSize,
            noiseGateDb = -55f,
            confidenceThreshold = 0.78f,
            targetChordMidis = targetMidis
        )
        assertTrue(frame.isNoteActive)
        assertEquals(targetMidis.toSet(), frame.matchedChordMidis)
    }
}
