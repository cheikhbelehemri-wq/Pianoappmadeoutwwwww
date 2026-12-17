package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.LabelOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.MicStatus
import com.example.audio.PitchFrame
import com.example.data.local.AudioAndUiSettings
import com.example.domain.model.SessionFlowMode
import com.example.ui.components.SpotlightTourOverlay
import com.example.ui.components.TourStepSpec
import com.example.ui.components.WaterfallPianoRoll
import com.example.ui.components.tourTarget
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalPianoColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.PracticeFeedback
import com.example.ui.viewmodel.PracticeUiState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private val hardwareKeyToMidi = mapOf(
    Key.A to 60, Key.W to 61, Key.S to 62, Key.E to 63, Key.D to 64,
    Key.F to 65, Key.T to 66, Key.G to 67, Key.Y to 68, Key.H to 69,
    Key.U to 70, Key.J to 71, Key.K to 72, Key.O to 73, Key.L to 74,
    Key.P to 75, Key.Semicolon to 76
)

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun PracticeScreen(
    state: PracticeUiState,
    pitchFrameFlow: StateFlow<PitchFrame>,
    settings: AudioAndUiSettings,
    onBack: () -> Unit,
    onBackToLibrary: () -> Unit,
    onToggleNoteLabels: () -> Unit,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit,
    onMicPermissionDenied: () -> Unit,
    onTogglePreviewMode: () -> Unit,
    onToggleDemoMode: () -> Unit,
    onEnableDemoExplicitly: () -> Unit,
    onRestart: () -> Unit,
    onStepBackward: () -> Unit,
    onSkipNote: () -> Unit,
    onScrubToStep: (Int) -> Unit,
    onPianoKeyPressed: (Int) -> Unit,
    onUpdateAudioSettings: (Float?, Float?, Float?) -> Unit,
    onKeyWidthScaleChange: (Float) -> Unit,
    onTempoMultiplierChange: (Float) -> Unit,
    onToggleLandscapeOrientation: () -> Unit,
    onCalibrateRoom: () -> Unit,
    showPracticeTour: Boolean = false,
    onDismissPracticeTour: () -> Unit = {},
    onReplayPracticeTour: () -> Unit = {}
) {
    BackHandler { onBack() }

    val strings = LocalStrings.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var showAudioSettings by remember { mutableStateOf(false) }
    var showAlignmentPopover by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val tourBounds = remember { mutableStateMapOf<String, Rect>() }

    DisposableEffect(activity, state.isLandscapeFullScreen) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity?.requestedOrientation = if (state.isLandscapeFullScreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartMic() else onMicPermissionDenied()
    }

    fun requestOrToggleMic() {
        if (state.isMicEnabled) {
            onStopMic()
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) onStartMic() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val song = state.song ?: return

    val (startMidi, endMidi) = remember(song) {
        val minM = song.minMidi()
        val maxM = song.maxMidi()
        val start = ((minM / 12) * 12).coerceIn(36, 60)
        val end = (((maxM / 12) + 1) * 12 - 1).coerceIn(start + 23, 95)
        start to end
    }

    val feedbackDisplay: Pair<String, Boolean>? = when (val fb = state.feedback) {
        is PracticeFeedback.Matched -> strings.feedbackMatched(fb.text) to false
        is PracticeFeedback.Mismatch -> strings.feedbackMismatch(fb.heard, fb.required) to true
        PracticeFeedback.PreviewPlaying -> strings.feedbackPreviewPlaying to false
        PracticeFeedback.PreviewDone -> strings.feedbackPreviewDone to false
        PracticeFeedback.DemoEnabled -> strings.feedbackDemoEnabled to false
        is PracticeFeedback.JumpedToStep -> strings.feedbackJumpedTo(fb.current, fb.total) to false
        null -> null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        val midi = hardwareKeyToMidi[event.key]
                        if (midi != null) {
                            onPianoKeyPressed(midi)
                            return@onPreviewKeyEvent true
                        }
                    }
                    false
                }
        ) {
            val isLandscapeLayout = maxWidth > maxHeight
            val keyboardHeight = if (isLandscapeLayout) {
                (maxHeight * 0.36f).coerceIn(104.dp, 165.dp)
            } else {
                (maxHeight * 0.25f).coerceIn(136.dp, 196.dp)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Sleek Borderless Top Toolbar
                CompactPracticeBar(
                    songTitle = strings.localizedSongTitle(song),
                    currentStepIndex = state.currentStepIndex,
                    totalSteps = state.activeSteps.size,
                    targetLabel = state.currentStep?.formattedLabel(state.handSelection) ?: "—",
                    feedbackText = feedbackDisplay?.first,
                    isFeedbackError = feedbackDisplay?.second == true,
                    isMicEnabled = state.isMicEnabled,
                    isPreviewPlaying = state.isPreviewPlaying,
                    isDemoMode = state.isDemoMode,
                    showLabels = settings.showNoteLabels,
                    isLandscapeLocked = state.isLandscapeFullScreen,
                    onBack = onBack,
                    onToggleMic = ::requestOrToggleMic,
                    onTogglePreview = onTogglePreviewMode,
                    onToggleDemo = onToggleDemoMode,
                    onToggleLabels = onToggleNoteLabels,
                    onStepBack = onStepBackward,
                    onSkip = onSkipNote,
                    onRestart = onRestart,
                    onToggleAlignment = { showAlignmentPopover = !showAlignmentPopover },
                    onToggleOrientation = onToggleLandscapeOrientation,
                    onOpenAudioSettings = { showAudioSettings = true },
                    onReplayTour = onReplayPracticeTour,
                    tourBounds = tourBounds
                )

                val animatedProgress by animateFloatAsState(
                    targetValue = state.progressFraction,
                    label = "waterfallProgress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                AnimatedVisibility(visible = showAlignmentPopover) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.keyAlignment,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = settings.keyWidthScale,
                                    onValueChange = onKeyWidthScaleChange,
                                    valueRange = 0.70f..1.55f,
                                    modifier = Modifier.weight(1f).testTag("key_width_slider")
                                )
                                Text(
                                    text = "${(settings.keyWidthScale * 100).roundToInt()}%",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }

                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.tempoLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = state.tempoMultiplier,
                                    onValueChange = onTempoMultiplierChange,
                                    valueRange = 0.5f..1.5f,
                                    modifier = Modifier.weight(1f).testTag("tempo_multiplier_slider")
                                )
                                Text(
                                    text = "${(state.tempoMultiplier * 100).roundToInt()}%",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = state.micStatus is MicStatus.PermissionRequired || state.micStatus is MicStatus.Error
                ) {
                    val errorMsg = (state.micStatus as? MicStatus.Error)?.let { strings.micErrorMessage(it.reason) }
                        ?: strings.micUnavailableBody
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = onEnableDemoExplicitly,
                                    modifier = Modifier.height(48.dp).testTag("fallback_enable_demo_button")
                                ) {
                                    Text(strings.enableDemoNow)
                                }
                                if (state.micStatus is MicStatus.PermissionRequired) {
                                    OutlinedButton(
                                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(strings.grantPermission)
                                    }
                                }
                            }
                        }
                    }
                }

                WaterfallPianoRoll(
                    steps = state.activeSteps,
                    currentStepIndex = state.currentStepIndex,
                    handSelection = state.handSelection,
                    startMidi = startMidi,
                    endMidi = endMidi,
                    keyWidthScale = settings.keyWidthScale,
                    targetNotes = state.currentRequiredNotes.toSet(),
                    matchedChordNotes = state.matchedNotesInChord,
                    flashingGreenNotes = state.flashingGreenNotes,
                    flashingErrorNotes = state.flashingErrorNotes,
                    showNoteLabels = settings.showNoteLabels,
                    onKeyPressed = onPianoKeyPressed,
                    onScrubToStep = onScrubToStep,
                    keyboardHeight = keyboardHeight,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            }
        }
        }

        if (showPracticeTour && !showAudioSettings && !state.isCompleted) {
            val tourSteps = remember(strings) {
                listOf(
                    TourStepSpec("practice_mic", strings.practiceTourMicTitle, strings.practiceTourMicBody),
                    TourStepSpec("practice_preview", strings.practiceTourPreviewTitle, strings.practiceTourPreviewBody),
                    TourStepSpec("practice_demo", strings.practiceTourDemoTitle, strings.practiceTourDemoBody),
                    TourStepSpec("practice_tools", strings.practiceTourToolsTitle, strings.practiceTourToolsBody)
                )
            }
            SpotlightTourOverlay(
                steps = tourSteps,
                targetBounds = tourBounds,
                onFinish = onDismissPracticeTour
            )
        }
    }

    if (showAudioSettings) {
        AudioSettingsSheet(
            state = state,
            pitchFrameFlow = pitchFrameFlow,
            settings = settings,
            onDismiss = { showAudioSettings = false },
            onUpdateAudioSettings = onUpdateAudioSettings,
            onCalibrateRoom = onCalibrateRoom,
            onToggleMic = ::requestOrToggleMic
        )
    }

    if (state.isCompleted && state.sessionFlowMode == SessionFlowMode.LEARN) {
        SummaryDialog(
            songTitle = strings.localizedSongTitle(song),
            elapsedSeconds = state.elapsedSeconds,
            mistakesCount = state.mistakesCount,
            accuracyPercent = state.accuracyPercent,
            onReplay = onRestart,
            onBackToLibrary = onBackToLibrary
        )
    }
}

@Composable
private fun CompactPracticeBar(
    songTitle: String,
    currentStepIndex: Int,
    totalSteps: Int,
    targetLabel: String,
    feedbackText: String?,
    isFeedbackError: Boolean,
    isMicEnabled: Boolean,
    isPreviewPlaying: Boolean,
    isDemoMode: Boolean,
    showLabels: Boolean,
    isLandscapeLocked: Boolean,
    onBack: () -> Unit,
    onToggleMic: () -> Unit,
    onTogglePreview: () -> Unit,
    onToggleDemo: () -> Unit,
    onToggleLabels: () -> Unit,
    onStepBack: () -> Unit,
    onSkip: () -> Unit,
    onRestart: () -> Unit,
    onToggleAlignment: () -> Unit,
    onToggleOrientation: () -> Unit,
    onOpenAudioSettings: () -> Unit,
    onReplayTour: () -> Unit,
    tourBounds: MutableMap<String, Rect>
) {
    val strings = LocalStrings.current
    val pianoColors = LocalPianoColors.current
    val stepCounter = if (totalSteps == 0) "0/0" else "${(currentStepIndex + 1).coerceAtMost(totalSteps)}/$totalSteps"
    var showToolsMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("practice_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backToLibrary
                    )
                }

                Column(modifier = Modifier.weight(0.6f, fill = false)) {
                    Text(
                        text = songTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stepCounter,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        AnimatedContent(
                            targetState = targetLabel,
                            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(80)) },
                            label = "targetNoteTransition"
                        ) { note ->
                            Text(
                                text = note,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                    .testTag("target_note_display")
                            )
                        }
                    }
                }

                if (feedbackText != null) {
                    val color = if (isFeedbackError) pianoColors.mismatchError else pianoColors.matchSuccess
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("practice_feedback_banner")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier
                        .tourTarget("practice_mic", tourBounds)
                        .testTag("mic_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (isMicEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = if (isMicEnabled) strings.micOn else strings.micOff,
                            tint = if (isMicEnabled) pianoColors.matchSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isMicEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(pianoColors.matchSuccess)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onTogglePreview,
                    modifier = Modifier
                        .tourTarget("practice_preview", tourBounds)
                        .testTag("preview_mode_button")
                ) {
                    Icon(
                        imageVector = if (isPreviewPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = strings.previewMode,
                        tint = if (isPreviewPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleDemo,
                    modifier = Modifier
                        .tourTarget("practice_demo", tourBounds)
                        .testTag("demo_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Piano,
                        contentDescription = strings.demoMode,
                        tint = if (isDemoMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("skip_note_button")
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = strings.skipNote)
                }

                Box {
                    IconButton(
                        onClick = { showToolsMenu = true },
                        modifier = Modifier
                            .tourTarget("practice_tools", tourBounds)
                            .testTag("practice_more_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = strings.moreTools,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showToolsMenu,
                        onDismissRequest = { showToolsMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.prevNote) },
                            leadingIcon = { Icon(Icons.Default.SkipPrevious, contentDescription = null) },
                            enabled = currentStepIndex > 0,
                            onClick = {
                                showToolsMenu = false
                                onStepBack()
                            },
                            modifier = Modifier.testTag("prev_note_button")
                        )
                        DropdownMenuItem(
                            text = { Text(strings.restartSong) },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                            onClick = {
                                showToolsMenu = false
                                onRestart()
                            },
                            modifier = Modifier.testTag("restart_song_button")
                        )
                        DropdownMenuItem(
                            text = { Text(if (showLabels) strings.hideLabels else strings.showLabels) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showLabels) Icons.AutoMirrored.Filled.Label else Icons.AutoMirrored.Filled.LabelOff,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showToolsMenu = false
                                onToggleLabels()
                            },
                            modifier = Modifier.testTag("toggle_labels_button")
                        )
                        DropdownMenuItem(
                            text = { Text("${strings.keyAlignment} · ${strings.tempoLabel}") },
                            leadingIcon = { Icon(Icons.Default.Straighten, contentDescription = null) },
                            onClick = {
                                showToolsMenu = false
                                onToggleAlignment()
                            },
                            modifier = Modifier.testTag("toggle_alignment_button")
                        )
                        DropdownMenuItem(
                            text = { Text(strings.orientationToggle) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ScreenRotation,
                                    contentDescription = null,
                                    tint = if (isLandscapeLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                showToolsMenu = false
                                onToggleOrientation()
                            },
                            modifier = Modifier.testTag("toggle_orientation_button")
                        )
                        DropdownMenuItem(
                            text = { Text(strings.audioSettings) },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                            onClick = {
                                showToolsMenu = false
                                onOpenAudioSettings()
                            },
                            modifier = Modifier.testTag("open_audio_settings_button")
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(strings.replayTour) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null) },
                            onClick = {
                                showToolsMenu = false
                                onReplayTour()
                            },
                            modifier = Modifier.testTag("practice_replay_tour_item")
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioSettingsSheet(
    state: PracticeUiState,
    pitchFrameFlow: StateFlow<PitchFrame>,
    settings: AudioAndUiSettings,
    onDismiss: () -> Unit,
    onUpdateAudioSettings: (Float?, Float?, Float?) -> Unit,
    onCalibrateRoom: () -> Unit,
    onToggleMic: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pitchFrame by pitchFrameFlow.collectAsStateWithLifecycle()
    val vuAnimated by animateFloatAsState(targetValue = pitchFrame.vuLevel, label = "sheetVu")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.audioSettings,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.vuMeterLabel, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${pitchFrame.dbFs.roundToInt()} dBFS",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                LinearProgressIndicator(
                    progress = { vuAnimated },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.noiseGateLabel, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${settings.noiseGateDb.roundToInt()} dB",
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.noiseGateDb,
                    onValueChange = { onUpdateAudioSettings(it, null, null) },
                    valueRange = -65f..-15f,
                    modifier = Modifier.testTag("noise_gate_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.confidenceLabel, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${(settings.confidenceThreshold * 100).roundToInt()}%",
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.confidenceThreshold,
                    onValueChange = { onUpdateAudioSettings(null, it, null) },
                    valueRange = 0.55f..0.95f,
                    modifier = Modifier.testTag("confidence_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.centsToleranceLabel, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "±${settings.centsTolerance.roundToInt()} cents",
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.centsTolerance,
                    onValueChange = { onUpdateAudioSettings(null, null, it) },
                    valueRange = 15f..55f,
                    modifier = Modifier.testTag("cents_tolerance_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!state.isMicEnabled) {
                    OutlinedButton(
                        onClick = onToggleMic,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.micOff)
                    }
                }
                Button(
                    enabled = !state.isCalibrating,
                    onClick = onCalibrateRoom,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("calibrate_room_button")
                ) {
                    if (state.isCalibrating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(strings.calibratingRoom)
                    } else {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.calibrateRoom)
                    }
                }
            }

            val calMsg = when {
                state.calibrationNeedsMic -> strings.calibrateNeedMic
                state.calibrationResultDb != null -> strings.calibrateDone(state.calibrationResultDb)
                else -> null
            }
            calMsg?.let { msg ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
