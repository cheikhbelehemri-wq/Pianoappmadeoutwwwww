package com.example.data.local

import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Song
import com.example.domain.music.NoteParser

object PresetSongs {
    fun createDefaults(): List<Song> {
        fun build(
            title: String,
            composer: String,
            difficulty: DifficultyLevel,
            bpm: Int,
            sequence: String
        ): Song = Song(
            title = title,
            composer = composer,
            difficulty = difficulty,
            bpm = bpm,
            steps = NoteParser.parseSequence(sequence).steps,
            isPreset = true
        )

        return listOf(
            build(
                title = "سلم دو الكبير (C Major)",
                composer = "تمرين أساسي",
                difficulty = DifficultyLevel.BEGINNER,
                bpm = 84,
                sequence = "C4 D4 E4 F4 G4 A4 B4 C5 B4 A4 G4 F4 E4 D4 C4"
            ),
            build(
                title = "Twinkle Twinkle Little Star",
                composer = "لحن كلاسيكي شعبي",
                difficulty = DifficultyLevel.BEGINNER,
                bpm = 96,
                sequence = "[L:C3|R:C4] C4 [L:E3|R:G4] G4 [L:F3|R:A4] A4 [L:C3|R:G4] [L:F3|R:F4] F4 [L:C3|R:E4] E4 [L:G3|R:D4] D4 [L:C3|R:C4] [L:C3|R:G4] G4 [L:G3|R:F4] F4 [L:C3|R:E4] E4 [L:G3|R:D4] [L:C3|R:G4] G4 [L:G3|R:F4] F4 [L:C3|R:E4] E4 [L:G3|R:D4]"
            ),
            build(
                title = "Ode to Joy",
                composer = "Ludwig van Beethoven",
                difficulty = DifficultyLevel.INTERMEDIATE,
                bpm = 104,
                sequence = "[L:C3|R:E4] E4 F4 G4 [L:G3|R:G4] F4 E4 D4 [L:C3|R:C4] C4 D4 E4 [L:G3|R:E4] D4 D4 [L:C3|R:E4] E4 F4 G4 [L:G3|R:G4] F4 E4 D4 [L:C3|R:C4] C4 D4 E4 [L:G3|R:D4] C4 C4"
            ),
            build(
                title = "تآلفات البوب (C - G - Am - F)",
                composer = "تدريب الأكوردات واليدين",
                difficulty = DifficultyLevel.INTERMEDIATE,
                bpm = 76,
                sequence = "[L:C3|R:C4,E4,G4] [L:C3|R:C4,E4,G4] [L:G3|R:B3,D4,G4] [L:G3|R:B3,D4,G4] [L:A3|R:C4,E4,A4] [L:A3|R:C4,E4,A4] [L:F3|R:A3,C4,F4] [L:C3|R:C4,E4,G4]"
            ),
            build(
                title = "Für Elise",
                composer = "Ludwig van Beethoven",
                difficulty = DifficultyLevel.ADVANCED,
                bpm = 112,
                sequence = "E5 D#5 E5 D#5 E5 B4 D5 C5 [L:A2|R:A4] E3 A3 [R:C4] E4 A4 [L:E3|R:B4] E3 G#3 [R:E4] G#4 B4 [L:A2|R:C5] E3 A3 [R:E4] E5 D#5 E5 D#5 E5 B4 D5 C5 [L:A2|R:A4]"
            )
        )
    }
}
