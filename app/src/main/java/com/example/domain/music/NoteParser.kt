package com.example.domain.music

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.MusicStep
import com.example.domain.model.Song
import org.json.JSONArray
import org.json.JSONObject

object NoteParser {
    private val noteOffsets = mapOf(
        "C" to 0,
        "C#" to 1, "DB" to 1,
        "D" to 2,
        "D#" to 3, "EB" to 3,
        "E" to 4, "FB" to 4,
        "E#" to 5, "F" to 5,
        "F#" to 6, "GB" to 6,
        "G" to 7,
        "G#" to 8, "AB" to 8,
        "A" to 9,
        "A#" to 10, "BB" to 10,
        "B" to 11, "CB" to 11
    )

    private val tokenRegex = Regex("""\[[^\]]+]|[^\s,]+""")
    private val singleNoteRegex = Regex("""^([A-Ga-g])([#bB]?)(-?\d)$""")

    fun parseSingleNoteToMidi(raw: String): Int? {
        val cleaned = raw.trim()
        val match = singleNoteRegex.matchEntire(cleaned) ?: return null
        val letter = match.groupValues[1].uppercase()
        val accidental = match.groupValues[2].let {
            when (it) {
                "#" -> "#"
                "b", "B" -> "B"
                else -> ""
            }
        }
        val octave = match.groupValues[3].toIntOrNull() ?: return null
        val offset = noteOffsets["$letter$accidental"] ?: return null
        val midi = (octave + 1) * 12 + offset
        return if (midi in 21..108) midi else null
    }

    data class ParseResult(
        val steps: List<MusicStep>,
        val invalidTokens: List<String>
    )

    /**
     * Supports:
     * - Single notes: C4 D4 E4 (auto-assigned Left if < C4, Right if >= C4)
     * - Chords: [C4,E4,G4]
     * - Explicit hands inside brackets: [L:C3,G3|R:E4], [L:A3], [R:C4,E4]
     */
    fun parseSequence(input: String): ParseResult {
        if (input.isBlank()) return ParseResult(emptyList(), emptyList())
        val steps = mutableListOf<MusicStep>()
        val invalid = mutableListOf<String>()

        tokenRegex.findAll(input).forEach { match ->
            val token = match.value.trim()
            if (token.startsWith("[") && token.endsWith("]")) {
                val inner = token.substring(1, token.length - 1).trim()
                if (inner.contains("L:", ignoreCase = true) || inner.contains("R:", ignoreCase = true)) {
                    val segments = inner.split('|')
                    val leftList = mutableListOf<Int>()
                    val rightList = mutableListOf<Int>()
                    var validToken = true

                    for (seg in segments) {
                        val trimmedSeg = seg.trim()
                        val colonIdx = trimmedSeg.indexOf(':')
                        if (colonIdx <= 0) {
                            validToken = false
                            break
                        }
                        val handTag = trimmedSeg.substring(0, colonIdx).trim().uppercase()
                        val notesPart = trimmedSeg.substring(colonIdx + 1)
                        val noteStrings = notesPart.split(',', ' ').map { it.trim() }.filter { it.isNotEmpty() }
                        val parsedMidis = noteStrings.mapNotNull { parseSingleNoteToMidi(it) }
                        if (parsedMidis.size != noteStrings.size || parsedMidis.isEmpty()) {
                            validToken = false
                            break
                        }
                        when (handTag) {
                            "L" -> leftList += parsedMidis
                            "R" -> rightList += parsedMidis
                            else -> {
                                validToken = false
                                break
                            }
                        }
                    }

                    if (validToken && (leftList.isNotEmpty() || rightList.isNotEmpty())) {
                        steps += MusicStep(
                            rightMidiNotes = rightList.distinct().sorted(),
                            leftMidiNotes = leftList.distinct().sorted()
                        )
                    } else {
                        invalid += token
                    }
                } else {
                    val parts = inner.split(',', ' ').map { it.trim() }.filter { it.isNotEmpty() }
                    if (parts.isEmpty()) {
                        invalid += token
                    } else {
                        val midis = parts.mapNotNull { parseSingleNoteToMidi(it) }.distinct().sorted()
                        if (midis.size == parts.distinct().size && midis.isNotEmpty()) {
                            steps += MusicStep(midiNotes = midis)
                        } else {
                            invalid += token
                        }
                    }
                }
            } else {
                val midi = parseSingleNoteToMidi(token)
                if (midi != null) {
                    steps += MusicStep(midiNotes = listOf(midi))
                } else if (token.isNotEmpty()) {
                    invalid += token
                }
            }
        }

        return ParseResult(steps, invalid)
    }
}

object SongJsonCodec {
    fun exportSongsToJson(songs: List<Song>): String {
        val array = JSONArray()
        songs.forEach { song ->
            array.put(songToJsonObject(song))
        }
        return JSONObject().apply {
            put("version", 1)
            put("songs", array)
        }.toString(2)
    }

    fun exportSingleSongToJson(song: Song): String = songToJsonObject(song).toString(2)

    private fun songToJsonObject(song: Song): JSONObject =
        JSONObject().apply {
            put("title", song.title)
            put("composer", song.composer)
            put("difficulty", song.difficulty.serializedName)
            put("bpm", song.bpm)
            put("notes", song.toSequenceString())
        }

    fun importSongsFromJson(rawJson: String): Result<List<Song>> {
        return runCatching {
            val trimmed = rawJson.trim()
            require(trimmed.isNotEmpty()) { "النص فارغ" }

            val jsonArray = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    if (obj.has("songs")) {
                        obj.getJSONArray("songs")
                    } else {
                        JSONArray().apply { put(obj) }
                    }
                }
                else -> error("صيغة JSON غير صالحة")
            }

            val parsed = mutableListOf<Song>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val title = obj.optString("title").trim()
                require(title.isNotEmpty()) { "عنوان الأغنية مفقود في العنصر ${i + 1}" }
                val composer = obj.optString("composer", "غير معروف").ifBlank { "غير معروف" }
                val difficulty = DifficultyLevel.fromString(obj.optString("difficulty"))
                val bpm = obj.optInt("bpm", 92).coerceIn(40, 220)
                val notesRaw = obj.optString("notes").ifBlank {
                    val arr = obj.optJSONArray("steps")
                    buildString {
                        if (arr != null) {
                            for (j in 0 until arr.length()) {
                                if (j > 0) append(' ')
                                append(arr.getString(j))
                            }
                        }
                    }
                }
                val result = NoteParser.parseSequence(notesRaw)
                require(result.steps.isNotEmpty()) { "لا توجد نوتات صالحة في الأغنية: $title" }
                parsed += Song(
                    title = title,
                    composer = composer,
                    difficulty = difficulty,
                    bpm = bpm,
                    steps = result.steps,
                    isPreset = false
                )
            }
            require(parsed.isNotEmpty()) { "لم يتم العثور على أغاني في الملف" }
            parsed
        }
    }
}
