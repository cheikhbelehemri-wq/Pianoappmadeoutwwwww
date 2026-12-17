package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MicStatus
import com.example.audio.MicrophonePitchEngine
import com.example.audio.PianoSynthPlayer
import com.example.audio.PitchFrame
import com.example.data.local.AppContainer
import com.example.data.local.AudioAndUiSettings
import com.example.data.local.SettingsRepository
import com.example.data.local.SongRepository
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.HandPracticeSelection
import com.example.domain.model.MusicStep
import com.example.domain.model.MusicTheory
import com.example.domain.model.SessionFlowMode
import com.example.domain.model.Song
import com.example.domain.music.MidiFileParser
import com.example.domain.music.SongJsonCodec
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class PracticeMode { WAIT, PREVIEW }

sealed class PracticeFeedback {
    data class Matched(val text: String) : PracticeFeedback()
    data class Mismatch(val heard: String, val required: String) : PracticeFeedback()
    data object PreviewPlaying : PracticeFeedback()
    data object PreviewDone : PracticeFeedback()
    data object DemoEnabled : PracticeFeedback()
    data class JumpedToStep(val current: Int, val total: Int) : PracticeFeedback()
}

sealed class AppScreen {
    data object Library : AppScreen()
    data class SongSetup(val songId: Long) : AppScreen()
    data class Practice(val songId: Long) : AppScreen()
}

data class LibraryUiState(
    val songs: List<Song> = emptyList(),
    val searchQuery: String = "",
    val selectedDifficulty: DifficultyLevel? = null,
    val statusBanner: String? = null,
    val language: AppLanguage = AppLanguage.AR
) {
    val filteredSongs: List<Song>
        get() {
            val strings = stringsFor(language)
            return songs.filter { song ->
                val matchesDifficulty = selectedDifficulty == null || song.difficulty == selectedDifficulty
                val query = searchQuery.trim()
                val matchesQuery = query.isEmpty() ||
                    song.title.contains(query, ignoreCase = true) ||
                    song.composer.contains(query, ignoreCase = true) ||
                    strings.localizedSongTitle(song).contains(query, ignoreCase = true) ||
                    strings.localizedSongComposer(song).contains(query, ignoreCase = true)
                matchesDifficulty && matchesQuery
            }
        }
}

data class PracticeUiState(
    val song: Song? = null,
    val activeSteps: List<MusicStep> = emptyList(),
    val handSelection: HandPracticeSelection = HandPracticeSelection.BOTH,
    val sessionFlowMode: SessionFlowMode = SessionFlowMode.LEARN,
    val currentStepIndex: Int = 0,
    val practiceMode: PracticeMode = PracticeMode.WAIT,
    val isPreviewPlaying: Boolean = false,
    val isDemoMode: Boolean = false,
    val isMicEnabled: Boolean = false,
    val micStatus: MicStatus = MicStatus.Idle,
    val matchedNotesInChord: Set<Int> = emptySet(),
    val flashingGreenNotes: Set<Int> = emptySet(),
    val flashingErrorNotes: Set<Int> = emptySet(),
    val feedback: PracticeFeedback? = null,
    val mistakesCount: Int = 0,
    val attemptsCount: Int = 0,
    val elapsedSeconds: Int = 0,
    val isCompleted: Boolean = false,
    val isCalibrating: Boolean = false,
    val calibrationResultDb: Int? = null,
    val calibrationNeedsMic: Boolean = false,
    val tempoMultiplier: Float = 1.0f,
    val isLandscapeFullScreen: Boolean = true
) {
    val currentStep: MusicStep?
        get() = activeSteps.getOrNull(currentStepIndex)

    val nextStep: MusicStep?
        get() = activeSteps.getOrNull(currentStepIndex + 1)

    val currentRequiredNotes: List<Int>
        get() = currentStep?.let { step ->
            step.activeNotesFor(handSelection).ifEmpty { step.midiNotes }
        } ?: emptyList()

    val nextRequiredNotes: List<Int>
        get() = nextStep?.let { step ->
            step.activeNotesFor(handSelection).ifEmpty { step.midiNotes }
        } ?: emptyList()

    val progressFraction: Float
        get() {
            val total = activeSteps.size
            if (total == 0) return 0f
            return if (isCompleted) 1f else (currentStepIndex.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    val accuracyPercent: Int
        get() {
            val total = activeSteps.size.coerceAtLeast(1)
            val denom = (total + mistakesCount).coerceAtLeast(1)
            return ((total.toFloat() / denom.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }
}

class PianoTrainerViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppContainer.getDatabase(application)
    private val songRepository = SongRepository(database.songDao())
    private val settingsRepository = SettingsRepository(application)
    private val pitchEngine = MicrophonePitchEngine()
    private val synthPlayer = PianoSynthPlayer()

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Library)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _selectedDifficulty = MutableStateFlow<DifficultyLevel?>(null)
    private val _libraryStatus = MutableStateFlow<String?>(null)

    val settings: StateFlow<AudioAndUiSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AudioAndUiSettings()
        )

    val libraryState: StateFlow<LibraryUiState> = combine(
        songRepository.songs,
        _searchQuery,
        _selectedDifficulty,
        _libraryStatus,
        settings
    ) { songs, query, diff, status, cfg ->
        LibraryUiState(
            songs = songs,
            searchQuery = query,
            selectedDifficulty = diff,
            statusBanner = status,
            language = cfg.language
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    private val _practiceState = MutableStateFlow(PracticeUiState())
    val practiceState: StateFlow<PracticeUiState> = _practiceState.asStateFlow()

    val pitchFrame: StateFlow<PitchFrame> = pitchEngine.pitchFrame

    private var previewJob: Job? = null
    private var freeplayJob: Job? = null
    private var timerJob: Job? = null
    private var greenFlashJob: Job? = null
    private var errorFlashJob: Job? = null

    private var lastMatchedMidis: Set<Int> = emptySet()
    private var lastMatchedTimeMs: Long = 0L
    private var silenceSeenSinceLastMatch: Boolean = true
    private var lastFrameRms: Float = 0f
    private var chordWindowStartMs: Long = 0L

    private var candidateWrongMidi: Int? = null
    private var candidateWrongCount: Int = 0
    private var lastWrongReportMs: Long = 0L
    private var lastWrongReportedMidi: Int? = null

    init {
        viewModelScope.launch {
            songRepository.ensurePresetsSeeded()
        }

        viewModelScope.launch {
            settings.collect { cfg ->
                pitchEngine.noiseGateDb = cfg.noiseGateDb
                pitchEngine.confidenceThreshold = cfg.confidenceThreshold
            }
        }

        viewModelScope.launch {
            pitchEngine.micStatus.collect { status ->
                _practiceState.update { state ->
                    state.copy(
                        micStatus = status,
                        isMicEnabled = status is MicStatus.Listening
                    )
                }
            }
        }

        viewModelScope.launch {
            pitchEngine.isCalibrating.collect { calibrating ->
                _practiceState.update { it.copy(isCalibrating = calibrating) }
            }
        }

        viewModelScope.launch {
            pitchEngine.pitchFrame.collect { frame ->
                handleIncomingPitchFrame(frame)
            }
        }
    }

    private fun currentStrings() = stringsFor(settings.value.language)

    // --- Library Actions ---

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDifficultyFilter(difficulty: DifficultyLevel?) {
        _selectedDifficulty.value = difficulty
    }

    fun clearLibraryStatus() {
        _libraryStatus.value = null
    }

    fun saveSong(song: Song) {
        viewModelScope.launch {
            songRepository.saveSong(song)
            _libraryStatus.value = currentStrings().songSavedMsg(song.title)
        }
    }

    fun deleteSong(song: Song) {
        viewModelScope.launch {
            songRepository.deleteSong(song.id)
            _libraryStatus.value = currentStrings().songDeletedMsg(song.title)
        }
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            songRepository.updateFavorite(song.id, !song.isFavorite)
        }
    }

    fun importSongsFromJson(rawJson: String): Result<Int> {
        val result = SongJsonCodec.importSongsFromJson(rawJson)
        result.onSuccess { imported ->
            viewModelScope.launch {
                songRepository.importSongs(imported)
                _libraryStatus.value = currentStrings().importedSongsCount(imported.size)
            }
        }
        return result.map { it.size }
    }

    fun exportAllSongsJson(): String = SongJsonCodec.exportSongsToJson(libraryState.value.songs)

    fun importSongFromMidi(bytes: ByteArray, fileName: String?): Result<Song> {
        val result = MidiFileParser.parse(bytes, fileName)
        result.onSuccess { song ->
            viewModelScope.launch {
                songRepository.saveSong(song)
                _libraryStatus.value = currentStrings().importedMidiSuccess(song.title, song.stepCount)
            }
        }.onFailure {
            _libraryStatus.value = currentStrings().importedMidiError
        }
        return result
    }

    // --- Settings Actions ---

    fun toggleDarkTheme() {
        viewModelScope.launch {
            settingsRepository.setDarkTheme(!settings.value.isDarkTheme)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun completeLanguageSetup() {
        viewModelScope.launch {
            settingsRepository.completeLanguageSetup()
        }
    }

    fun markLibraryTourSeen() {
        viewModelScope.launch {
            settingsRepository.setLibraryTourSeen(true)
        }
    }

    fun replayLibraryTour() {
        viewModelScope.launch {
            settingsRepository.setLibraryTourSeen(false)
        }
    }

    fun markPracticeTourSeen() {
        viewModelScope.launch {
            settingsRepository.setPracticeTourSeen(true)
        }
    }

    fun replayPracticeTour() {
        viewModelScope.launch {
            settingsRepository.setPracticeTourSeen(false)
        }
    }

    fun toggleShowNoteLabels() {
        viewModelScope.launch {
            settingsRepository.setShowNoteLabels(!settings.value.showNoteLabels)
        }
    }

    fun setKeyWidthScale(scale: Float) {
        viewModelScope.launch {
            settingsRepository.setKeyWidthScale(scale)
        }
    }

    fun updateAudioSettings(
        noiseGateDb: Float? = null,
        confidenceThreshold: Float? = null,
        centsTolerance: Float? = null
    ) {
        viewModelScope.launch {
            settingsRepository.updateAudioSettings(noiseGateDb, confidenceThreshold, centsTolerance)
        }
    }

    fun runRoomCalibration() {
        if (!practiceState.value.isMicEnabled) {
            _practiceState.update {
                it.copy(calibrationNeedsMic = true, calibrationResultDb = null)
            }
            return
        }
        viewModelScope.launch {
            _practiceState.update { it.copy(calibrationNeedsMic = false, calibrationResultDb = null) }
            pitchEngine.beginCalibration()
            delay(1500L)
            val newGate = pitchEngine.finishCalibration()
            settingsRepository.updateAudioSettings(noiseGateDb = newGate)
            _practiceState.update {
                it.copy(calibrationResultDb = newGate.toInt())
            }
        }
    }

    // --- Navigation & Practice Session Lifecycle ---

    fun openSongSetup(song: Song) {
        _currentScreen.value = AppScreen.SongSetup(song.id)
    }

    fun startPractice(
        song: Song,
        flowMode: SessionFlowMode = SessionFlowMode.LEARN,
        handSelection: HandPracticeSelection = if (song.hasLeftHandNotes && song.hasRightHandNotes) {
            HandPracticeSelection.BOTH
        } else {
            HandPracticeSelection.RIGHT_ONLY
        }
    ) {
        stopPreview()
        stopFreeplayScroll()
        resetSessionTracking()
        val steps = song.stepsForHand(handSelection)
        _practiceState.value = PracticeUiState(
            song = song,
            activeSteps = steps,
            handSelection = handSelection,
            sessionFlowMode = flowMode,
            currentStepIndex = 0,
            practiceMode = PracticeMode.WAIT,
            isDemoMode = false,
            micStatus = pitchEngine.micStatus.value,
            isMicEnabled = pitchEngine.micStatus.value is MicStatus.Listening,
            isLandscapeFullScreen = true
        )
        val firstRequired = steps.firstOrNull()?.let {
            it.activeNotesFor(handSelection).ifEmpty { it.midiNotes }
        } ?: emptyList()
        pitchEngine.targetChordMidis = firstRequired
        _currentScreen.value = AppScreen.Practice(song.id)
        startSessionTimer()
        if (flowMode == SessionFlowMode.FREEPLAY) {
            startFreeplayScroll()
        }
    }

    fun navigateBackToSetupOrLibrary() {
        stopPreview()
        stopFreeplayScroll()
        stopMicrophone()
        timerJob?.cancel()
        synthPlayer.stopAll()
        val songId = _practiceState.value.song?.id
        _currentScreen.value = if (songId != null) AppScreen.SongSetup(songId) else AppScreen.Library
    }

    fun navigateBackToLibrary() {
        stopPreview()
        stopFreeplayScroll()
        stopMicrophone()
        timerJob?.cancel()
        synthPlayer.stopAll()
        _currentScreen.value = AppScreen.Library
    }

    fun toggleLandscapeFullScreen() {
        _practiceState.update { it.copy(isLandscapeFullScreen = !it.isLandscapeFullScreen) }
    }

    fun setTempoMultiplier(multiplier: Float) {
        _practiceState.update { it.copy(tempoMultiplier = multiplier.coerceIn(0.5f, 1.5f)) }
    }

    fun restartSong() {
        val state = _practiceState.value
        state.song ?: return
        stopPreview()
        stopFreeplayScroll()
        resetSessionTracking()
        _practiceState.update {
            it.copy(
                currentStepIndex = 0,
                practiceMode = PracticeMode.WAIT,
                isPreviewPlaying = false,
                matchedNotesInChord = emptySet(),
                flashingGreenNotes = emptySet(),
                flashingErrorNotes = emptySet(),
                feedback = null,
                mistakesCount = 0,
                attemptsCount = 0,
                elapsedSeconds = 0,
                isCompleted = false
            )
        }
        pitchEngine.targetChordMidis = _practiceState.value.currentRequiredNotes
        startSessionTimer()
        if (state.sessionFlowMode == SessionFlowMode.FREEPLAY) {
            startFreeplayScroll()
        }
    }

    fun jumpToStep(targetIndex: Int) {
        val state = _practiceState.value
        if (state.activeSteps.isEmpty()) return
        val clamped = targetIndex.coerceIn(0, state.activeSteps.lastIndex)
        if (clamped == state.currentStepIndex && !state.isCompleted) return
        val step = state.activeSteps[clamped]
        val reqNotes = step.activeNotesFor(state.handSelection).ifEmpty { step.midiNotes }
        resetDebounceForNotes(reqNotes)
        _practiceState.update {
            it.copy(
                currentStepIndex = clamped,
                isCompleted = false,
                matchedNotesInChord = emptySet(),
                flashingErrorNotes = emptySet(),
                feedback = PracticeFeedback.JumpedToStep(clamped + 1, state.activeSteps.size)
            )
        }
    }

    fun stepBackward() {
        val state = _practiceState.value
        if (state.currentStepIndex <= 0 || state.isCompleted) return
        jumpToStep(state.currentStepIndex - 1)
    }

    fun skipNote() {
        val state = _practiceState.value
        val song = state.song ?: return
        if (state.isCompleted) return
        advanceToNextStep(song, wasMatched = false)
    }

    fun toggleDemoMode() {
        _practiceState.update { state ->
            val nextDemo = !state.isDemoMode
            state.copy(
                isDemoMode = nextDemo,
                feedback = if (nextDemo) PracticeFeedback.DemoEnabled else null
            )
        }
    }

    fun enableDemoModeExplicitly() {
        _practiceState.update {
            it.copy(
                isDemoMode = true,
                feedback = PracticeFeedback.DemoEnabled
            )
        }
    }

    fun startMicrophone() {
        pitchEngine.start()
    }

    fun stopMicrophone() {
        pitchEngine.stop()
    }

    fun onMicPermissionDenied() {
        pitchEngine.markPermissionDenied()
    }

    fun togglePreviewMode() {
        val state = _practiceState.value
        if (state.practiceMode == PracticeMode.PREVIEW && state.isPreviewPlaying) {
            stopPreview()
            _practiceState.update {
                it.copy(practiceMode = PracticeMode.WAIT, isPreviewPlaying = false, feedback = null)
            }
            if (state.sessionFlowMode == SessionFlowMode.FREEPLAY) {
                startFreeplayScroll()
            }
        } else {
            stopFreeplayScroll()
            startPreviewPlayback()
        }
    }

    private fun startPreviewPlayback() {
        val state = _practiceState.value
        val song = state.song ?: return
        val steps = state.activeSteps
        if (steps.isEmpty()) return
        stopPreview()
        _practiceState.update {
            it.copy(
                practiceMode = PracticeMode.PREVIEW,
                isPreviewPlaying = true,
                isCompleted = false,
                matchedNotesInChord = emptySet(),
                feedback = PracticeFeedback.PreviewPlaying
            )
        }
        val startIndex = state.currentStepIndex.coerceIn(0, steps.lastIndex)
        previewJob = viewModelScope.launch {
            for (idx in startIndex until steps.size) {
                if (!isActive) break
                val step = steps[idx]
                val notesToPlay = step.activeNotesFor(state.handSelection).ifEmpty { step.midiNotes }
                val effectiveBpm = (song.bpm * _practiceState.value.tempoMultiplier).coerceIn(36f, 240f)
                val beatMs = (60_000f / effectiveBpm) * step.durationBeats
                val stepDelayMs = beatMs.toLong().coerceIn(220L, 1800L)

                _practiceState.update {
                    it.copy(
                        currentStepIndex = idx,
                        flashingGreenNotes = notesToPlay.toSet()
                    )
                }
                synthPlayer.playChord(notesToPlay, (stepDelayMs * 0.92).toLong())
                delay(stepDelayMs)
            }
            _practiceState.update {
                it.copy(
                    practiceMode = PracticeMode.WAIT,
                    isPreviewPlaying = false,
                    flashingGreenNotes = emptySet(),
                    currentStepIndex = 0,
                    feedback = PracticeFeedback.PreviewDone
                )
            }
            resetDebounceForNotes(_practiceState.value.currentRequiredNotes)
        }
    }

    private fun startFreeplayScroll() {
        val state = _practiceState.value
        val song = state.song ?: return
        val steps = state.activeSteps
        if (steps.isEmpty()) return
        stopFreeplayScroll()
        freeplayJob = viewModelScope.launch {
            while (isActive) {
                val curState = _practiceState.value
                if (curState.isCompleted || curState.practiceMode == PracticeMode.PREVIEW) {
                    delay(200L)
                    continue
                }
                val idx = curState.currentStepIndex.coerceIn(0, steps.lastIndex)
                val step = steps[idx]
                val effectiveBpm = (song.bpm * curState.tempoMultiplier).coerceIn(36f, 240f)
                val stepMs = ((60_000f / effectiveBpm) * step.durationBeats).toLong().coerceIn(260L, 2000L)
                pitchEngine.targetChordMidis = curState.currentRequiredNotes
                delay(stepMs)
                if (_practiceState.value.currentStepIndex == idx && !_practiceState.value.isCompleted) {
                    advanceToNextStep(song, wasMatched = false)
                }
            }
        }
    }

    private fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
        synthPlayer.stopAll()
    }

    private fun stopFreeplayScroll() {
        freeplayJob?.cancel()
        freeplayJob = null
    }

    // --- Interactive Virtual Key Press ---

    fun onPianoKeyPressed(midi: Int) {
        synthPlayer.playNote(midi, 600L)
        val state = _practiceState.value
        if (!state.isDemoMode || state.isCompleted || state.practiceMode == PracticeMode.PREVIEW) return
        val song = state.song ?: return
        val reqNotes = state.currentRequiredNotes
        if (reqNotes.isEmpty()) return
        processPlayedNote(midi = midi, cents = 0f, song = song, requiredNotes = reqNotes, fromDemo = true)
    }

    // --- Real-Time Microphone Note Evaluation ---

    private fun handleIncomingPitchFrame(frame: PitchFrame) {
        val state = _practiceState.value
        if (!state.isMicEnabled || state.isCompleted || state.practiceMode == PracticeMode.PREVIEW) {
            lastFrameRms = frame.rmsEnergy
            return
        }
        val song = state.song ?: return
        val reqNotes = state.currentRequiredNotes
        if (reqNotes.isEmpty()) return

        if (!frame.isNoteActive) {
            silenceSeenSinceLastMatch = true
            candidateWrongCount = 0
            candidateWrongMidi = null
            lastFrameRms = frame.rmsEnergy
            return
        }

        val now = frame.timestampMs
        val detectedMidi = frame.detectedMidi
        val centsLimit = settings.value.centsTolerance

        if (reqNotes.size > 1) {
            val targetSet = reqNotes.toSet()
            val accumulated = state.matchedNotesInChord.toMutableSet()

            if (accumulated.isNotEmpty() && now - chordWindowStartMs > 950L) {
                accumulated.clear()
            }

            val newlyHit = mutableSetOf<Int>()
            newlyHit += frame.matchedChordMidis.filter { it in targetSet }
            if (detectedMidi != null && detectedMidi in targetSet && abs(frame.cents) <= centsLimit) {
                if (!isBlockedByCooldown(setOf(detectedMidi), now, frame.rmsEnergy)) {
                    newlyHit += detectedMidi
                }
            }

            if (newlyHit.isNotEmpty()) {
                if (accumulated.isEmpty()) chordWindowStartMs = now
                accumulated += newlyHit
                _practiceState.update { it.copy(matchedNotesInChord = accumulated) }

                if (accumulated.containsAll(targetSet)) {
                    onStepMatched(song, reqNotes, null, now)
                }
                lastFrameRms = frame.rmsEnergy
                return
            }
        }

        if (detectedMidi == null) {
            lastFrameRms = frame.rmsEnergy
            return
        }

        if (isBlockedByCooldown(setOf(detectedMidi), now, frame.rmsEnergy)) {
            lastFrameRms = frame.rmsEnergy
            return
        }

        if (reqNotes.size == 1 && detectedMidi == reqNotes.first() && abs(frame.cents) <= centsLimit) {
            onStepMatched(song, reqNotes, frame.cents, now)
        } else if (detectedMidi !in reqNotes) {
            if (candidateWrongMidi == detectedMidi) {
                candidateWrongCount++
            } else {
                candidateWrongMidi = detectedMidi
                candidateWrongCount = 1
            }

            if (candidateWrongCount >= 2 &&
                (lastWrongReportedMidi != detectedMidi || now - lastWrongReportMs > 800L)
            ) {
                lastWrongReportedMidi = detectedMidi
                lastWrongReportMs = now
                reportWrongNote(detectedMidi, reqNotes)
            }
        }

        lastFrameRms = frame.rmsEnergy
    }

    private fun processPlayedNote(
        midi: Int,
        cents: Float,
        song: Song,
        requiredNotes: List<Int>,
        fromDemo: Boolean
    ) {
        val now = System.currentTimeMillis()
        if (requiredNotes.size > 1) {
            val targetSet = requiredNotes.toSet()
            if (midi in targetSet) {
                val accumulated = _practiceState.value.matchedNotesInChord.toMutableSet()
                if (accumulated.isEmpty() || now - chordWindowStartMs > 1200L) {
                    accumulated.clear()
                    chordWindowStartMs = now
                }
                accumulated += midi
                _practiceState.update { it.copy(matchedNotesInChord = accumulated) }
                if (accumulated.containsAll(targetSet)) {
                    onStepMatched(song, requiredNotes, if (fromDemo) null else cents, now)
                }
            } else {
                reportWrongNote(midi, requiredNotes)
            }
            return
        }

        if (midi == requiredNotes.first()) {
            onStepMatched(song, requiredNotes, if (fromDemo) null else cents, now)
        } else {
            reportWrongNote(midi, requiredNotes)
        }
    }

    private fun isBlockedByCooldown(candidateMidis: Set<Int>, now: Long, currentRms: Float): Boolean {
        val elapsed = now - lastMatchedTimeMs
        if (elapsed < 120L) return true
        if (candidateMidis == lastMatchedMidis) {
            val isNewOnset = lastFrameRms > 0f && currentRms > lastFrameRms * 1.45f
            if (!silenceSeenSinceLastMatch && !isNewOnset && elapsed < 420L) {
                return true
            }
            if (elapsed < 210L) return true
        }
        return false
    }

    private fun onStepMatched(song: Song, matchedNotes: List<Int>, cents: Float?, now: Long) {
        lastMatchedMidis = matchedNotes.toSet()
        lastMatchedTimeMs = now
        silenceSeenSinceLastMatch = false
        candidateWrongMidi = null
        candidateWrongCount = 0

        val label = matchedNotes.joinToString(" + ") { MusicTheory.midiToNoteName(it) }
        val centsText = cents?.let {
            val sign = if (it >= 0f) "+" else ""
            "$label ($sign${it.toInt()}c)"
        } ?: label

        triggerGreenFlash(matchedNotes.toSet())
        _practiceState.update {
            it.copy(
                attemptsCount = it.attemptsCount + 1,
                matchedNotesInChord = emptySet(),
                flashingErrorNotes = emptySet(),
                feedback = PracticeFeedback.Matched(centsText)
            )
        }
        advanceToNextStep(song, wasMatched = true)
    }

    private fun reportWrongNote(heardMidi: Int, requiredNotes: List<Int>) {
        val heardName = MusicTheory.midiToNoteName(heardMidi)
        val targetName = requiredNotes.joinToString(" + ") { MusicTheory.midiToNoteName(it) }
        triggerErrorFlash(setOf(heardMidi))
        _practiceState.update {
            it.copy(
                mistakesCount = it.mistakesCount + 1,
                attemptsCount = it.attemptsCount + 1,
                feedback = PracticeFeedback.Mismatch(heardName, targetName)
            )
        }
    }

    private fun advanceToNextStep(song: Song, wasMatched: Boolean) {
        val state = _practiceState.value
        val nextIdx = state.currentStepIndex + 1
        if (nextIdx >= state.activeSteps.size) {
            timerJob?.cancel()
            stopFreeplayScroll()
            pitchEngine.targetChordMidis = emptyList()
            val finalAccuracy = state.accuracyPercent
            _practiceState.update {
                it.copy(
                    isCompleted = true,
                    matchedNotesInChord = emptySet()
                )
            }
            if (state.sessionFlowMode == SessionFlowMode.LEARN) {
                viewModelScope.launch {
                    songRepository.updateBestScore(song.id, finalAccuracy)
                }
            }
        } else {
            val nextStep = state.activeSteps[nextIdx]
            val reqNotes = nextStep.activeNotesFor(state.handSelection).ifEmpty { nextStep.midiNotes }
            pitchEngine.targetChordMidis = reqNotes
            _practiceState.update {
                it.copy(
                    currentStepIndex = nextIdx,
                    matchedNotesInChord = emptySet(),
                    feedback = if (wasMatched) it.feedback else null
                )
            }
        }
    }

    private fun triggerGreenFlash(notes: Set<Int>) {
        greenFlashJob?.cancel()
        _practiceState.update { it.copy(flashingGreenNotes = notes) }
        greenFlashJob = viewModelScope.launch {
            delay(300L)
            _practiceState.update { it.copy(flashingGreenNotes = emptySet()) }
        }
    }

    private fun triggerErrorFlash(notes: Set<Int>) {
        errorFlashJob?.cancel()
        _practiceState.update { it.copy(flashingErrorNotes = notes) }
        errorFlashJob = viewModelScope.launch {
            delay(420L)
            _practiceState.update { it.copy(flashingErrorNotes = emptySet()) }
        }
    }

    private fun resetSessionTracking() {
        lastMatchedMidis = emptySet()
        lastMatchedTimeMs = 0L
        silenceSeenSinceLastMatch = true
        lastFrameRms = 0f
        chordWindowStartMs = 0L
        candidateWrongMidi = null
        candidateWrongCount = 0
        lastWrongReportMs = 0L
        lastWrongReportedMidi = null
    }

    private fun resetDebounceForNotes(notes: List<Int>) {
        pitchEngine.targetChordMidis = notes
        silenceSeenSinceLastMatch = true
        chordWindowStartMs = 0L
    }

    private fun startSessionTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val state = _practiceState.value
                if (!state.isCompleted && state.practiceMode == PracticeMode.WAIT) {
                    _practiceState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pitchEngine.stop()
        synthPlayer.release()
    }
}
