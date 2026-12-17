package com.example.domain.music

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.HandSide
import com.example.domain.model.MusicStep
import com.example.domain.model.Song
import kotlin.math.roundToInt

object MidiFileParser {

    private const val MAX_STEPS = 800
    private val genericTrackNames = setOf(
        "untitled", "track", "track 1", "track 2", "piano", "grand piano",
        "acoustic grand piano", "right", "left", "right hand", "left hand",
        "treble", "bass", "rh", "lh", "midi", "tempo", "conductor"
    )

    private data class MidiNoteEvent(
        val tick: Long,
        val trackIndex: Int,
        val midi: Int
    )

    private class ByteReader(private val data: ByteArray) {
        var pos: Int = 0
            private set

        val remaining: Int get() = (data.size - pos).coerceAtLeast(0)

        fun hasRemaining(count: Int = 1): Boolean = pos + count <= data.size

        fun readUByte(): Int {
            if (pos >= data.size) error("Unexpected end of MIDI file")
            return data[pos++].toInt() and 0xFF
        }

        fun peekUByte(): Int {
            if (pos >= data.size) error("Unexpected end of MIDI file")
            return data[pos].toInt() and 0xFF
        }

        fun readUShortBE(): Int {
            val b0 = readUByte()
            val b1 = readUByte()
            return (b0 shl 8) or b1
        }

        fun readIntBE(): Int {
            val b0 = readUByte()
            val b1 = readUByte()
            val b2 = readUByte()
            val b3 = readUByte()
            return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        }

        fun readAscii(length: Int): String {
            if (!hasRemaining(length)) error("Unexpected end of MIDI header")
            val text = String(data, pos, length, Charsets.US_ASCII)
            pos += length
            return text
        }

        fun readBytes(length: Int): ByteArray {
            val safeLen = length.coerceIn(0, remaining)
            val slice = data.copyOfRange(pos, pos + safeLen)
            pos += safeLen
            return slice
        }

        fun skip(length: Int) {
            pos = (pos + length.coerceAtLeast(0)).coerceAtMost(data.size)
        }

        fun readVlq(): Int {
            var value = 0
            for (i in 0 until 4) {
                if (!hasRemaining()) break
                val b = readUByte()
                value = (value shl 7) or (b and 0x7F)
                if ((b and 0x80) == 0) return value
            }
            return value
        }
    }

    fun cleanTitleFromFileName(fileName: String?): String {
        if (fileName.isNullOrBlank()) return ""
        val base = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("""\.(mid|midi)$""", RegexOption.IGNORE_CASE), "")
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
        return base
    }

    fun parse(bytes: ByteArray, fallbackFileName: String? = null): Result<Song> = runCatching {
        require(bytes.size >= 14) { "Invalid MIDI file: too short" }
        val reader = ByteReader(bytes)

        val headerTag = reader.readAscii(4)
        require(headerTag == "MThd") { "Invalid MIDI header (expected MThd)" }

        val headerLength = reader.readIntBE()
        require(headerLength >= 6) { "Invalid MIDI header length" }

        val format = reader.readUShortBE()
        require(format in 0..2) { "Unsupported MIDI format: $format" }

        val declaredTracks = reader.readUShortBE()
        val division = reader.readUShortBE()
        if (headerLength > 6) {
            reader.skip(headerLength - 6)
        }

        val ticksPerQuarter: Int = if ((division and 0x8000) == 0) {
            division.coerceAtLeast(1)
        } else {
            val rawFps = -((division shr 8).toByte().toInt())
            val ticksPerFrame = (division and 0xFF).coerceAtLeast(1)
            val fps = if (rawFps == 29) 30 else rawFps.coerceAtLeast(24)
            ((fps * ticksPerFrame) / 2).coerceAtLeast(1)
        }

        val allNoteEvents = mutableListOf<MidiNoteEvent>()
        var detectedBpm: Int? = null
        var firstSequenceTitle: String? = null
        var trackIndex = 0

        while (reader.hasRemaining(8) && trackIndex < declaredTracks.coerceAtLeast(64)) {
            val chunkId = reader.readAscii(4)
            val chunkLength = reader.readIntBE().coerceAtLeast(0)
            val chunkEnd = (reader.pos + chunkLength).coerceAtMost(bytes.size)

            if (chunkId != "MTrk") {
                reader.skip(chunkLength)
                continue
            }

            val trackReader = ByteReader(bytes.copyOfRange(reader.pos, chunkEnd))
            reader.skip(chunkLength)

            var currentTick = 0L
            var runningStatus = 0

            while (trackReader.hasRemaining()) {
                val delta = trackReader.readVlq().toLong()
                if (format == 2 && trackIndex > 0 && currentTick == 0L) {
                    // Offset Format 2 tracks sequentially if encountered
                    val lastTick = allNoteEvents.maxOfOrNull { it.tick } ?: 0L
                    currentTick = lastTick + ticksPerQuarter + delta
                } else {
                    currentTick += delta
                }

                if (!trackReader.hasRemaining()) break
                val nextByte = trackReader.peekUByte()
                val status: Int
                if ((nextByte and 0x80) != 0) {
                    status = trackReader.readUByte()
                    if (status < 0xF0) {
                        runningStatus = status
                    } else if (status == 0xF0 || status == 0xF7 || status == 0xFF) {
                        runningStatus = 0
                    }
                } else {
                    if (runningStatus == 0) break
                    status = runningStatus
                }

                when {
                    status == 0xFF -> {
                        if (!trackReader.hasRemaining()) break
                        val metaType = trackReader.readUByte()
                        val metaLen = trackReader.readVlq()
                        val metaData = trackReader.readBytes(metaLen)
                        when (metaType) {
                            0x2F -> break // End of Track
                            0x51 -> {
                                if (metaData.size >= 3 && detectedBpm == null) {
                                    val usPerBeat =
                                        ((metaData[0].toInt() and 0xFF) shl 16) or
                                            ((metaData[1].toInt() and 0xFF) shl 8) or
                                            (metaData[2].toInt() and 0xFF)
                                    if (usPerBeat > 0) {
                                        detectedBpm = (60_000_000.0 / usPerBeat.toDouble())
                                            .roundToInt()
                                            .coerceIn(40, 220)
                                    }
                                }
                            }
                            0x03 -> {
                                if (firstSequenceTitle == null && metaData.isNotEmpty()) {
                                    val rawName = String(metaData, Charsets.UTF_8)
                                        .replace("\u0000", "")
                                        .trim()
                                    if (isMeaningfulTitle(rawName)) {
                                        firstSequenceTitle = rawName
                                    }
                                }
                            }
                        }
                    }
                    status == 0xF0 || status == 0xF7 -> {
                        val sysExLen = trackReader.readVlq()
                        trackReader.skip(sysExLen)
                    }
                    status in 0xF1..0xF6 -> {
                        when (status) {
                            0xF2 -> trackReader.skip(2)
                            0xF1, 0xF3 -> trackReader.skip(1)
                        }
                    }
                    status >= 0xF8 -> {
                        // System real-time single byte, no payload
                    }
                    else -> {
                        val eventType = status and 0xF0
                        val channel = status and 0x0F
                        when (eventType) {
                            0x80 -> {
                                if (trackReader.hasRemaining(2)) {
                                    trackReader.readUByte()
                                    trackReader.readUByte()
                                } else break
                            }
                            0x90 -> {
                                if (trackReader.hasRemaining(2)) {
                                    val note = trackReader.readUByte()
                                    val velocity = trackReader.readUByte()
                                    // Exclude channel 9 (General MIDI Drums / Percussion)
                                    if (velocity > 0 && channel != 9 && note in 21..108) {
                                        allNoteEvents += MidiNoteEvent(
                                            tick = currentTick,
                                            trackIndex = trackIndex,
                                            midi = note
                                        )
                                    }
                                } else break
                            }
                            0xA0, 0xB0, 0xE0 -> {
                                if (trackReader.hasRemaining(2)) {
                                    trackReader.skip(2)
                                } else break
                            }
                            0xC0, 0xD0 -> {
                                if (trackReader.hasRemaining(1)) {
                                    trackReader.skip(1)
                                } else break
                            }
                        }
                    }
                }
            }
            trackIndex++
        }

        require(allNoteEvents.isNotEmpty()) { "No playable piano notes found in MIDI file" }

        val sortedEvents = allNoteEvents.sortedWith(compareBy<MidiNoteEvent> { it.tick }.thenBy { it.midi })
        val trackHandHints = inferTrackHands(sortedEvents)

        val chordWindowTicks = (ticksPerQuarter / 16).coerceAtLeast(1).toLong()
        val grouped = mutableListOf<Pair<Long, List<MidiNoteEvent>>>()
        var currentGroupStart = sortedEvents.first().tick
        var currentBucket = mutableListOf<MidiNoteEvent>()

        for (event in sortedEvents) {
            if (event.tick - currentGroupStart <= chordWindowTicks) {
                currentBucket += event
            } else {
                grouped += currentGroupStart to currentBucket
                currentGroupStart = event.tick
                currentBucket = mutableListOf(event)
            }
        }
        if (currentBucket.isNotEmpty()) {
            grouped += currentGroupStart to currentBucket
        }

        val cappedGroups = if (grouped.size > MAX_STEPS) grouped.take(MAX_STEPS) else grouped
        val steps = cappedGroups.mapIndexed { idx, (tick, events) ->
            val nextTick = cappedGroups.getOrNull(idx + 1)?.first
            val rawBeats = if (nextTick != null && nextTick > tick) {
                (nextTick - tick).toFloat() / ticksPerQuarter.toFloat()
            } else {
                1.0f
            }
            val durationBeats = rawBeats.coerceIn(0.25f, 4.0f)

            val leftNotes = mutableListOf<Int>()
            val rightNotes = mutableListOf<Int>()
            events.forEach { ev ->
                val hint = trackHandHints[ev.trackIndex]
                val side = hint ?: if (ev.midi < 60) HandSide.LEFT else HandSide.RIGHT
                when (side) {
                    HandSide.LEFT -> leftNotes += ev.midi
                    HandSide.RIGHT -> rightNotes += ev.midi
                }
            }
            MusicStep(
                rightMidiNotes = rightNotes.distinct().sorted(),
                leftMidiNotes = leftNotes.distinct().sorted(),
                durationBeats = durationBeats
            )
        }

        require(steps.isNotEmpty()) { "No valid steps extracted from MIDI file" }

        val bpm = detectedBpm ?: 96
        val difficulty = estimateDifficulty(steps, bpm)
        val cleanedFileName = cleanTitleFromFileName(fallbackFileName)
        val finalTitle = when {
            cleanedFileName.isNotBlank() && !isGenericName(cleanedFileName) -> cleanedFileName
            !firstSequenceTitle.isNullOrBlank() -> firstSequenceTitle
            cleanedFileName.isNotBlank() -> cleanedFileName
            else -> "MIDI Piece"
        }

        Song(
            title = finalTitle,
            composer = "MIDI Import",
            difficulty = difficulty,
            bpm = bpm,
            steps = steps,
            isPreset = false
        )
    }

    private fun isMeaningfulTitle(raw: String): Boolean {
        if (raw.length < 2) return false
        return !isGenericName(raw)
    }

    private fun isGenericName(raw: String): Boolean {
        val norm = raw.trim().lowercase()
        if (norm in genericTrackNames) return true
        if (Regex("""^(track|trk|midi)\s*\d+$""").matches(norm)) return true
        return false
    }

    private fun inferTrackHands(events: List<MidiNoteEvent>): Map<Int, HandSide> {
        val byTrack = events.groupBy { it.trackIndex }
        if (byTrack.size < 2) return emptyMap()

        val averages = byTrack.mapValues { (_, list) ->
            list.map { it.midi }.average()
        }
        val minAvg = averages.values.minOrNull() ?: return emptyMap()
        val maxAvg = averages.values.maxOrNull() ?: return emptyMap()

        if (maxAvg - minAvg < 5.0) return emptyMap()

        return averages.mapValues { (_, avg) ->
            if (avg < 59.0) HandSide.LEFT else HandSide.RIGHT
        }
    }

    private fun estimateDifficulty(steps: List<MusicStep>, bpm: Int): DifficultyLevel {
        val chordSteps = steps.count { it.midiNotes.size > 1 }
        val chordRatio = chordSteps.toFloat() / steps.size.coerceAtLeast(1).toFloat()
        val bothHands = steps.any { it.leftMidiNotes.isNotEmpty() } && steps.any { it.rightMidiNotes.isNotEmpty() }
        return when {
            steps.size <= 48 && !bothHands && chordRatio < 0.15f && bpm <= 115 -> DifficultyLevel.BEGINNER
            steps.size <= 140 && bpm <= 140 && chordRatio < 0.55f -> DifficultyLevel.INTERMEDIATE
            else -> DifficultyLevel.ADVANCED
        }
    }
}
