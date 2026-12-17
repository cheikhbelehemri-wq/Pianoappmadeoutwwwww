package com.example

import com.example.domain.music.MidiFileParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class MidiFileParserTest {

    private fun buildMidiFile(
        format: Int,
        ticksPerQuarter: Int,
        tracks: List<ByteArray>
    ): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("MThd".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0, 0, 0, 6))
        out.write(byteArrayOf((format shr 8).toByte(), (format and 0xFF).toByte()))
        out.write(byteArrayOf((tracks.size shr 8).toByte(), (tracks.size and 0xFF).toByte()))
        out.write(byteArrayOf((ticksPerQuarter shr 8).toByte(), (ticksPerQuarter and 0xFF).toByte()))

        tracks.forEach { trackBody ->
            out.write("MTrk".toByteArray(Charsets.US_ASCII))
            val len = trackBody.size
            out.write(
                byteArrayOf(
                    ((len shr 24) and 0xFF).toByte(),
                    ((len shr 16) and 0xFF).toByte(),
                    ((len shr 8) and 0xFF).toByte(),
                    (len and 0xFF).toByte()
                )
            )
            out.write(trackBody)
        }
        return out.toByteArray()
    }

    @Test
    fun parseFormat0Midi_extractsTempoChordsAndRunningStatus() {
        val track = ByteArrayOutputStream().apply {
            // Delta 0: Set Tempo 500,000 us -> 120 BPM (0x07A120)
            write(byteArrayOf(0x00, 0xFF.toByte(), 0x51, 0x03, 0x07, 0xA1.toByte(), 0x20))
            // Delta 0: Note On C4 (60) vel 90
            write(byteArrayOf(0x00, 0x90.toByte(), 60, 90))
            // Delta 0: Running status E4 (64) vel 90 & G4 (67) vel 90 -> Chord!
            write(byteArrayOf(0x00, 64, 90, 0x00, 67, 90))
            // Delta 480 (1 beat later): Note Off via vel 0, then Note On D4 (62)
            write(byteArrayOf(0x83.toByte(), 0x60, 60, 0, 0x00, 64, 0, 0x00, 67, 0))
            write(byteArrayOf(0x00, 62, 85))
            // Delta 240 (0.5 beat later): Note On E4 (64)
            write(byteArrayOf(0x81.toByte(), 0x70, 64, 85))
            // End of Track
            write(byteArrayOf(0x00, 0xFF.toByte(), 0x2F, 0x00))
        }.toByteArray()

        val bytes = buildMidiFile(format = 0, ticksPerQuarter = 480, tracks = listOf(track))
        val song = MidiFileParser.parse(bytes, "happy_chord_test.mid").getOrThrow()

        assertEquals("happy chord test", song.title)
        assertEquals(120, song.bpm)
        assertEquals(3, song.steps.size)
        assertEquals(listOf(60, 64, 67), song.steps[0].midiNotes)
        assertEquals(1.0f, song.steps[0].durationBeats, 0.01f)
        assertEquals(listOf(62), song.steps[1].midiNotes)
        assertEquals(0.5f, song.steps[1].durationBeats, 0.01f)
        assertEquals(listOf(64), song.steps[2].midiNotes)
    }

    @Test
    fun parseFormat1Midi_separatesHandsAndIgnoresDrumChannel() {
        val metaTrack = ByteArrayOutputStream().apply {
            val titleBytes = "Moonlight Study".toByteArray(Charsets.UTF_8)
            write(byteArrayOf(0x00, 0xFF.toByte(), 0x03, titleBytes.size.toByte()))
            write(titleBytes)
            // 90 BPM = 666,667 us = 0x0A2C2B
            write(byteArrayOf(0x00, 0xFF.toByte(), 0x51, 0x03, 0x0A, 0x2C, 0x2B))
            write(byteArrayOf(0x00, 0xFF.toByte(), 0x2F, 0x00))
        }.toByteArray()

        val rightHandTrack = ByteArrayOutputStream().apply {
            write(byteArrayOf(0x00, 0x90.toByte(), 64, 80)) // E4
            write(byteArrayOf(0x83.toByte(), 0x60, 0x90.toByte(), 67, 80)) // G4 after 480 ticks
            // Drum hit on Channel 9 (0x99) must be ignored
            write(byteArrayOf(0x00, 0x99.toByte(), 36, 100))
            write(byteArrayOf(0x00, 0xFF.toByte(), 0x2F, 0x00))
        }.toByteArray()

        val leftHandTrack = ByteArrayOutputStream().apply {
            write(byteArrayOf(0x00, 0x91.toByte(), 48, 75)) // C3
            write(byteArrayOf(0x83.toByte(), 0x60, 0x91.toByte(), 55, 75)) // G3
            write(byteArrayOf(0x00, 0xFF.toByte(), 0x2F, 0x00))
        }.toByteArray()

        val bytes = buildMidiFile(
            format = 1,
            ticksPerQuarter = 480,
            tracks = listOf(metaTrack, rightHandTrack, leftHandTrack)
        )
        val song = MidiFileParser.parse(bytes, "Track 1.mid").getOrThrow()

        assertEquals("Moonlight Study", song.title)
        assertEquals(90, song.bpm)
        assertEquals(2, song.steps.size)
        assertEquals(listOf(48), song.steps[0].leftMidiNotes)
        assertEquals(listOf(64), song.steps[0].rightMidiNotes)
        assertEquals(listOf(55), song.steps[1].leftMidiNotes)
        assertEquals(listOf(67), song.steps[1].rightMidiNotes)
    }

    @Test
    fun parseInvalidBytes_returnsFailure() {
        val result = MidiFileParser.parse("not a midi file".toByteArray(), "bad.mid")
        assertTrue(result.isFailure)
    }
}
