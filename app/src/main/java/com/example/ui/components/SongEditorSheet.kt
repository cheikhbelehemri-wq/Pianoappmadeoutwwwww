package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.MusicTheory
import com.example.domain.model.Song
import com.example.domain.music.NoteParser
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SongEditorSheet(
    initialSong: Song?,
    onDismiss: () -> Unit,
    onSave: (Song) -> Unit,
    onExportSingleJson: (Song) -> Unit,
    onImportMidi: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialSong) { mutableStateOf(initialSong?.title ?: "") }
    var composer by remember(initialSong) { mutableStateOf(initialSong?.composer ?: "") }
    var difficulty by remember(initialSong) { mutableStateOf(initialSong?.difficulty ?: DifficultyLevel.BEGINNER) }
    var bpmFloat by remember(initialSong) { mutableFloatStateOf((initialSong?.bpm ?: 92).toFloat()) }
    var sequenceText by remember(initialSong) {
        mutableStateOf(initialSong?.toSequenceString() ?: "C4 D4 E4 G4")
    }
    var isChordMode by remember { mutableStateOf(false) }
    val pendingChordMidis = remember { mutableStateListOf<Int>() }

    val parseResult = remember(sequenceText) { NoteParser.parseSequence(sequenceText) }
    val canSave = title.isNotBlank() && parseResult.steps.isNotEmpty() && parseResult.invalidTokens.isEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialSong == null) strings.addSong else strings.editSong,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = strings.cancel)
                }
            }

            if (initialSong == null && onImportMidi != null) {
                OutlinedButton(
                    onClick = onImportMidi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("editor_import_midi_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.importMidiFromFile)
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.songTitleLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
            )

            OutlinedTextField(
                value = composer,
                onValueChange = { composer = it },
                label = { Text(strings.songComposerLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("editor_composer_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.songDifficultyLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DifficultyLevel.entries.forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(strings.difficultyLabel(level)) },
                            modifier = Modifier.testTag("editor_diff_${level.name.lowercase()}")
                        )
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.songBpmLabel, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${bpmFloat.roundToInt()} BPM",
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = bpmFloat,
                    onValueChange = { bpmFloat = it },
                    valueRange = 50f..160f
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = sequenceText,
                    onValueChange = { sequenceText = it },
                    label = { Text(strings.notesSequenceLabel) },
                    minLines = 2,
                    maxLines = 4,
                    isError = parseResult.invalidTokens.isNotEmpty(),
                    supportingText = {
                        if (parseResult.invalidTokens.isNotEmpty()) {
                            Text(strings.invalidTokensPrefix(parseResult.invalidTokens.joinToString(", ")))
                        } else {
                            Text(strings.validStepsCount(parseResult.steps.size))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("editor_notes_input")
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.miniPianoTitle,
                        style = MaterialTheme.typography.labelLarge
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Switch(
                                checked = isChordMode,
                                onCheckedChange = {
                                    isChordMode = it
                                    if (!it) pendingChordMidis.clear()
                                },
                                modifier = Modifier.testTag("editor_chord_mode_switch")
                            )
                            Text(
                                text = strings.chordBuilderMode,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    val tokens = sequenceText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                                    sequenceText = if (tokens.size <= 1) "" else tokens.dropLast(1).joinToString(" ")
                                },
                                modifier = Modifier.testTag("editor_backspace_note")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = strings.backspaceNote
                                )
                            }
                            IconButton(
                                onClick = {
                                    sequenceText = ""
                                    pendingChordMidis.clear()
                                },
                                modifier = Modifier.testTag("editor_clear_notes")
                            ) {
                                Icon(
                                    Icons.Default.DeleteSweep,
                                    contentDescription = strings.clearNotes
                                )
                            }
                        }
                    }

                    if (isChordMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val previewChord = if (pendingChordMidis.isEmpty()) {
                                strings.chooseChordNotes
                            } else {
                                "[" + pendingChordMidis.sorted().joinToString(",") { MusicTheory.midiToNoteName(it) } + "]"
                            }
                            Text(
                                text = previewChord,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Button(
                                enabled = pendingChordMidis.isNotEmpty(),
                                onClick = {
                                    val token = "[" + pendingChordMidis.sorted().joinToString(",") {
                                        MusicTheory.midiToNoteName(it)
                                    } + "]"
                                    sequenceText = if (sequenceText.isBlank()) token else "${sequenceText.trim()} $token"
                                    pendingChordMidis.clear()
                                },
                                modifier = Modifier.testTag("editor_commit_chord_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(strings.commitChord)
                            }
                        }
                    }

                    InteractivePianoKeyboard(
                        startMidi = 48,
                        endMidi = 76,
                        targetNotes = pendingChordMidis.toSet(),
                        nextNotes = emptySet(),
                        matchedChordNotes = emptySet(),
                        flashingGreenNotes = emptySet(),
                        flashingErrorNotes = emptySet(),
                        showNoteLabels = true,
                        keyHeight = 132.dp,
                        minWhiteKeyWidth = 38.dp,
                        showScrollControls = true,
                        onKeyPressed = { midi ->
                            if (isChordMode) {
                                if (midi in pendingChordMidis) pendingChordMidis.remove(midi)
                                else pendingChordMidis.add(midi)
                            } else {
                                val noteName = MusicTheory.midiToNoteName(midi)
                                sequenceText = if (sequenceText.isBlank()) noteName else "${sequenceText.trim()} $noteName"
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialSong != null && canSave) {
                    OutlinedButton(
                        onClick = {
                            onExportSingleJson(
                                initialSong.copy(
                                    title = title.trim(),
                                    composer = composer.trim().ifBlank { "Custom" },
                                    difficulty = difficulty,
                                    bpm = bpmFloat.roundToInt(),
                                    steps = parseResult.steps
                                )
                            )
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.exportJson)
                    }
                }

                Button(
                    enabled = canSave,
                    onClick = {
                        onSave(
                            Song(
                                id = initialSong?.id ?: 0L,
                                title = title.trim(),
                                composer = composer.trim().ifBlank { "Custom" },
                                difficulty = difficulty,
                                bpm = bpmFloat.roundToInt(),
                                steps = parseResult.steps,
                                isPreset = initialSong?.isPreset ?: false,
                                bestScorePercent = initialSong?.bestScorePercent ?: 0,
                                isFavorite = initialSong?.isFavorite ?: false,
                                createdAt = initialSong?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("editor_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.saveSong)
                }
            }
        }
    }
}

@Composable
fun JsonImportExportDialog(
    initialExportJson: String,
    onDismiss: () -> Unit,
    onPickJsonFile: () -> Unit,
    onExportToFile: () -> Unit,
    onImportRawJson: (String) -> Result<Int>
) {
    val strings = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    var jsonInput by remember { mutableStateOf(initialExportJson) }
    var feedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.jsonDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickJsonFile,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("json_pick_file_button")
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.importFromFile, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onExportToFile,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("json_export_file_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportToFile, maxLines = 1)
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text(strings.pasteJsonLabel) },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("json_text_area")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(jsonInput))
                            feedback = strings.copiedToClipboard
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.copyJsonAction)
                    }
                }

                feedback?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = onImportRawJson(jsonInput)
                    result.onSuccess {
                        onDismiss()
                    }.onFailure { err ->
                        feedback = err.message ?: "JSON Error"
                    }
                },
                modifier = Modifier.testTag("json_import_confirm_button")
            ) {
                Text(strings.importTextAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
