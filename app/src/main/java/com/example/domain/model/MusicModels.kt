package com.example.domain.model

import kotlin.math.roundToInt

enum class DifficultyLevel(val arabicLabel: String, val serializedName: String) {
    BEGINNER("مبتدئ", "BEGINNER"),
    INTERMEDIATE("متوسط", "INTERMEDIATE"),
    ADVANCED("متقدم", "ADVANCED");

    companion object {
        fun fromString(value: String?): DifficultyLevel {
            val normalized = value?.trim()?.uppercase()
            return entries.firstOrNull {
                it.name == normalized ||
                    it.serializedName == normalized ||
                    it.arabicLabel == value?.trim()
            } ?: BEGINNER
        }
    }
}

enum class HandSide {
    LEFT,
    RIGHT
}

enum class HandPracticeSelection(val arabicLabel: String) {
    RIGHT_ONLY("اليد اليمنى"),
    LEFT_ONLY("اليد اليسرى"),
    BOTH("كلتا اليدين")
}

enum class SessionFlowMode(val arabicLabel: String) {
    LEARN("تعلّم"),
    FREEPLAY("عزف حر")
}

data class MusicStep(
    val rightMidiNotes: List<Int> = emptyList(),
    val leftMidiNotes: List<Int> = emptyList(),
    val durationBeats: Float = 1.0f
) {
    // Convenience constructor for single-list usage
    constructor(midiNotes: List<Int>, durationBeats: Float = 1.0f) : this(
        rightMidiNotes = midiNotes.filter { it >= 60 }.sorted(),
        leftMidiNotes = midiNotes.filter { it < 60 }.sorted(),
        durationBeats = durationBeats
    )

    val midiNotes: List<Int>
        get() = (leftMidiNotes + rightMidiNotes).distinct().sorted()

    val isChord: Boolean get() = midiNotes.size > 1

    fun activeNotesFor(handSelection: HandPracticeSelection): List<Int> = when (handSelection) {
        HandPracticeSelection.RIGHT_ONLY -> rightMidiNotes
        HandPracticeSelection.LEFT_ONLY -> leftMidiNotes
        HandPracticeSelection.BOTH -> midiNotes
    }

    fun formattedLabel(handSelection: HandPracticeSelection = HandPracticeSelection.BOTH): String {
        val notes = activeNotesFor(handSelection).ifEmpty { midiNotes }
        return if (notes.size <= 1) {
            notes.firstOrNull()?.let { MusicTheory.midiToNoteName(it) } ?: ""
        } else {
            notes.joinToString(" + ") { MusicTheory.midiToNoteName(it) }
        }
    }

    fun compactToken(): String {
        val hasLeft = leftMidiNotes.isNotEmpty()
        val hasRight = rightMidiNotes.isNotEmpty()
        return when {
            hasLeft && hasRight -> {
                val l = leftMidiNotes.joinToString(",") { MusicTheory.midiToNoteName(it) }
                val r = rightMidiNotes.joinToString(",") { MusicTheory.midiToNoteName(it) }
                "[L:$l|R:$r]"
            }
            hasLeft -> {
                val l = leftMidiNotes.joinToString(",") { MusicTheory.midiToNoteName(it) }
                if (leftMidiNotes.size == 1 && leftMidiNotes.first() < 60) l else "[L:$l]"
            }
            else -> {
                val r = rightMidiNotes.joinToString(",") { MusicTheory.midiToNoteName(it) }
                if (rightMidiNotes.size == 1 && rightMidiNotes.first() >= 60) r
                else if (rightMidiNotes.size > 1 && rightMidiNotes.all { it >= 60 }) "[$r]"
                else "[R:$r]"
            }
        }
    }
}

data class Song(
    val id: Long = 0L,
    val title: String,
    val composer: String,
    val difficulty: DifficultyLevel,
    val bpm: Int = 92,
    val steps: List<MusicStep>,
    val isPreset: Boolean = false,
    val bestScorePercent: Int = 0,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val stepCount: Int get() = steps.size

    val hasLeftHandNotes: Boolean get() = steps.any { it.leftMidiNotes.isNotEmpty() }
    val hasRightHandNotes: Boolean get() = steps.any { it.rightMidiNotes.isNotEmpty() }

    val estimatedDurationSeconds: Int
        get() {
            if (steps.isEmpty()) return 0
            val totalBeats = steps.sumOf { it.durationBeats.toDouble() }
            val secondsPerBeat = 60.0 / bpm.coerceIn(40, 220)
            return (totalBeats * secondsPerBeat).roundToInt().coerceAtLeast(3)
        }

    fun minMidi(): Int = steps.flatMap { it.midiNotes }.minOrNull() ?: 60

    fun maxMidi(): Int = steps.flatMap { it.midiNotes }.maxOrNull() ?: 72

    fun toSequenceString(): String = steps.joinToString(" ") { it.compactToken() }

    fun stepsForHand(selection: HandPracticeSelection): List<MusicStep> {
        return when (selection) {
            HandPracticeSelection.BOTH -> steps
            HandPracticeSelection.RIGHT_ONLY -> steps.filter { it.rightMidiNotes.isNotEmpty() }.ifEmpty { steps }
            HandPracticeSelection.LEFT_ONLY -> steps.filter { it.leftMidiNotes.isNotEmpty() }.ifEmpty { steps }
        }
    }
}

object MusicTheory {
    private val sharpNames = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val blackPitchClasses = setOf(1, 3, 6, 8, 10)

    fun isBlackKey(midi: Int): Boolean = ((midi % 12) + 12) % 12 in blackPitchClasses

    fun midiToNoteName(midi: Int): String {
        val pc = ((midi % 12) + 12) % 12
        val octave = (midi / 12) - 1
        return "${sharpNames[pc]}$octave"
    }

    fun midiToFrequency(midi: Int): Double =
        440.0 * Math.pow(2.0, (midi - 69) / 12.0)

    fun frequencyToNearestMidi(frequencyHz: Double): Int {
        if (frequencyHz <= 0.0) return 60
        val midiFloat = 69.0 + 12.0 * (kotlin.math.ln(frequencyHz / 440.0) / kotlin.math.ln(2.0))
        return midiFloat.roundToInt().coerceIn(21, 108)
    }

    fun centsDeviation(frequencyHz: Double, targetMidi: Int): Float {
        if (frequencyHz <= 0.0) return 0f
        val targetFreq = midiToFrequency(targetMidi)
        return (1200.0 * (kotlin.math.ln(frequencyHz / targetFreq) / kotlin.math.ln(2.0))).toFloat()
    }
}
