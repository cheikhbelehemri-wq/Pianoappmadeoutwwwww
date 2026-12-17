package com.example

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.Song
import com.example.domain.music.SongJsonCodec
import com.example.ui.components.FirstLaunchLanguageScreen
import com.example.ui.components.JsonImportExportDialog
import com.example.ui.components.SongEditorSheet
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SongSetupScreen
import com.example.ui.theme.PianoCoachTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.PianoTrainerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PianoCoachApp()
        }
    }
}

@Composable
fun PianoCoachApp(viewModel: PianoTrainerViewModel = viewModel()) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingSong by remember { mutableStateOf<Song?>(null) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf("") }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                viewModel.importSongsFromJson(content)
                showJsonDialog = false
            }
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(pendingExportJson.ifBlank { viewModel.exportAllSongsJson() })
                }
            }
        }
    }

    val openMidiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri)
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null) {
                viewModel.importSongFromMidi(bytes, fileName)
                showEditorSheet = false
                showJsonDialog = false
            }
        }
    }

    val launchMidiPicker = {
        openMidiLauncher.launch(
            arrayOf(
                "audio/midi",
                "audio/x-midi",
                "audio/sp-midi",
                "application/x-midi",
                "application/octet-stream",
                "*/*"
            )
        )
    }

    val localizedStrings = remember(settings.language) { stringsFor(settings.language) }

    PianoCoachTheme(darkTheme = settings.isDarkTheme) {
        CompositionLocalProvider(
            LocalStrings provides localizedStrings,
            LocalLayoutDirection provides settings.language.layoutDirection
        ) {
            when {
                !settings.hasLoadedFromStore -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }

                !settings.hasCompletedLanguageSetup -> {
                    FirstLaunchLanguageScreen(
                        selectedLanguage = settings.language,
                        onSelectLanguage = viewModel::setLanguage,
                        onContinue = viewModel::completeLanguageSetup
                    )
                }

                else -> {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screenTransition"
                    ) { screen ->
                        when (screen) {
                            is AppScreen.Library -> {
                                LibraryScreen(
                                    state = libraryState,
                                    isDarkTheme = settings.isDarkTheme,
                                    currentLanguage = settings.language,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onToggleTheme = viewModel::toggleDarkTheme,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onSelectDifficulty = viewModel::selectDifficultyFilter,
                                    onOpenSong = viewModel::openSongSetup,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddSongClick = {
                                        editingSong = null
                                        showEditorSheet = true
                                    },
                                    onEditSongClick = { song ->
                                        editingSong = song
                                        showEditorSheet = true
                                    },
                                    onDeleteSongClick = viewModel::deleteSong,
                                    onOpenJsonDialog = {
                                        pendingExportJson = viewModel.exportAllSongsJson()
                                        showJsonDialog = true
                                    },
                                    onImportMidiClick = launchMidiPicker,
                                    onClearStatus = viewModel::clearLibraryStatus,
                                    showLibraryTour = !settings.hasSeenLibraryTour && !showEditorSheet && !showJsonDialog,
                                    onDismissLibraryTour = viewModel::markLibraryTourSeen,
                                    onReplayLibraryTour = viewModel::replayLibraryTour
                                )
                            }

                    is AppScreen.SongSetup -> {
                        val song = libraryState.songs.firstOrNull { it.id == screen.songId }
                        if (song != null) {
                            SongSetupScreen(
                                song = song,
                                onBack = viewModel::navigateBackToLibrary,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onContinue = { flowMode, handSelection ->
                                    viewModel.startPractice(song, flowMode, handSelection)
                                }
                            )
                        }
                    }

                    is AppScreen.Practice -> {
                        PracticeScreen(
                            state = practiceState,
                            pitchFrameFlow = viewModel.pitchFrame,
                            settings = settings,
                            onBack = viewModel::navigateBackToSetupOrLibrary,
                            onBackToLibrary = viewModel::navigateBackToLibrary,
                            onToggleNoteLabels = viewModel::toggleShowNoteLabels,
                            onStartMic = viewModel::startMicrophone,
                            onStopMic = viewModel::stopMicrophone,
                            onMicPermissionDenied = viewModel::onMicPermissionDenied,
                            onTogglePreviewMode = viewModel::togglePreviewMode,
                            onToggleDemoMode = viewModel::toggleDemoMode,
                            onEnableDemoExplicitly = viewModel::enableDemoModeExplicitly,
                            onRestart = viewModel::restartSong,
                            onStepBackward = viewModel::stepBackward,
                            onSkipNote = viewModel::skipNote,
                            onScrubToStep = viewModel::jumpToStep,
                            onPianoKeyPressed = viewModel::onPianoKeyPressed,
                            onUpdateAudioSettings = viewModel::updateAudioSettings,
                            onKeyWidthScaleChange = viewModel::setKeyWidthScale,
                            onTempoMultiplierChange = viewModel::setTempoMultiplier,
                            onToggleLandscapeOrientation = viewModel::toggleLandscapeFullScreen,
                            onCalibrateRoom = viewModel::runRoomCalibration,
                            showPracticeTour = !settings.hasSeenPracticeTour,
                            onDismissPracticeTour = viewModel::markPracticeTourSeen,
                            onReplayPracticeTour = viewModel::replayPracticeTour
                        )
                    }
                }
            }

            if (showEditorSheet) {
                SongEditorSheet(
                    initialSong = editingSong,
                    onDismiss = { showEditorSheet = false },
                    onSave = { song ->
                        viewModel.saveSong(song)
                        showEditorSheet = false
                    },
                    onExportSingleJson = { song ->
                        pendingExportJson = SongJsonCodec.exportSingleSongToJson(song)
                        showEditorSheet = false
                        showJsonDialog = true
                    },
                    onImportMidi = launchMidiPicker
                )
            }

            if (showJsonDialog) {
                JsonImportExportDialog(
                    initialExportJson = pendingExportJson.ifBlank { viewModel.exportAllSongsJson() },
                    onDismiss = { showJsonDialog = false },
                    onPickJsonFile = { openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    onExportToFile = {
                        pendingExportJson = pendingExportJson.ifBlank { viewModel.exportAllSongsJson() }
                        createJsonLauncher.launch("piano_coach_songs.json")
                    },
                    onImportRawJson = viewModel::importSongsFromJson
                )
            }
                }
            }
        }
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }.getOrNull() ?: uri.lastPathSegment
}
