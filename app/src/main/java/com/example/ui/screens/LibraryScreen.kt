package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Song
import com.example.ui.components.SpotlightTourOverlay
import com.example.ui.components.TourStepSpec
import com.example.ui.components.tourTarget
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalPianoColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.LibraryUiState

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    isDarkTheme: Boolean,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectDifficulty: (DifficultyLevel?) -> Unit,
    onOpenSong: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddSongClick: () -> Unit,
    onEditSongClick: (Song) -> Unit,
    onDeleteSongClick: (Song) -> Unit,
    onOpenJsonDialog: () -> Unit,
    onImportMidiClick: () -> Unit,
    onClearStatus: () -> Unit,
    showLibraryTour: Boolean = false,
    onDismissLibraryTour: () -> Unit = {},
    onReplayLibraryTour: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val tourBounds = remember { mutableStateMapOf<String, Rect>() }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearStatus()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val columns = when {
                    maxWidth >= 900.dp -> 3
                    maxWidth >= 600.dp -> 2
                    else -> 1
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Clean Editorial Header
                    item(span = { GridItemSpan(columns) }) {
                        StudioTopHeader(
                            isDarkTheme = isDarkTheme,
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                            onToggleTheme = onToggleTheme,
                            onOpenJsonDialog = onOpenJsonDialog,
                            onImportMidiClick = onImportMidiClick,
                            onAddSongClick = onAddSongClick,
                            onReplayTour = onReplayLibraryTour,
                            tourBounds = tourBounds
                        )
                    }

                    // Clean Borderless Search + Difficulty Tab Strip
                    item(span = { GridItemSpan(columns) }) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .padding(top = 4.dp, bottom = 6.dp)
                                .tourTarget("lib_search", tourBounds)
                        ) {
                            CleanSearchBar(
                                query = state.searchQuery,
                                placeholder = strings.searchHint,
                                onQueryChange = onSearchChange
                            )

                            DifficultyTabRow(
                                selectedDifficulty = state.selectedDifficulty,
                                onSelectDifficulty = onSelectDifficulty
                            )
                        }
                    }

                    if (state.filteredSongs.isEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = strings.emptyLibraryTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = strings.emptyLibrarySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(state.filteredSongs, key = { _, song -> song.id }) { index, song ->
                            RepertoireRowCard(
                                song = song,
                                onOpen = { onOpenSong(song) },
                                onToggleFavorite = { onToggleFavorite(song) },
                                onEdit = { onEditSongClick(song) },
                                onDelete = { onDeleteSongClick(song) },
                                modifier = if (index == 0) Modifier.tourTarget("lib_song", tourBounds) else Modifier
                            )
                        }
                    }
                }
            }
        }

        if (showLibraryTour && state.filteredSongs.isNotEmpty()) {
            val tourSteps = remember(strings) {
                listOf(
                    TourStepSpec("lib_import", strings.libTourImportTitle, strings.libTourImportBody),
                    TourStepSpec("lib_add", strings.libTourAddTitle, strings.libTourAddBody),
                    TourStepSpec("lib_search", strings.libTourSearchTitle, strings.libTourSearchBody),
                    TourStepSpec("lib_song", strings.libTourSongTitle, strings.libTourSongBody)
                )
            }
            SpotlightTourOverlay(
                steps = tourSteps,
                targetBounds = tourBounds,
                onFinish = onDismissLibraryTour
            )
        }
    }
}

@Composable
private fun StudioTopHeader(
    isDarkTheme: Boolean,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenJsonDialog: () -> Unit,
    onImportMidiClick: () -> Unit,
    onAddSongClick: () -> Unit,
    onReplayTour: () -> Unit,
    tourBounds: MutableMap<String, Rect>
) {
    val strings = LocalStrings.current
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = strings.appSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Language selector pill
            Box {
                Surface(
                    onClick = { showLanguageMenu = true },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("language_selector_button")
                ) {
                    Text(
                        text = currentLanguage.code.uppercase(),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                DropdownMenu(
                    expanded = showLanguageMenu,
                    onDismissRequest = { showLanguageMenu = false }
                ) {
                    AppLanguage.entries.forEach { lang ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${lang.nativeLabel} (${lang.code.uppercase()})",
                                    fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal,
                                    color = if (lang == currentLanguage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                showLanguageMenu = false
                                onSelectLanguage(lang)
                            },
                            modifier = Modifier.testTag("lang_option_${lang.code}")
                        )
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { showImportMenu = true },
                    modifier = Modifier
                        .tourTarget("lib_import", tourBounds)
                        .testTag("open_import_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FileOpen,
                        contentDescription = strings.importMidi,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = showImportMenu,
                    onDismissRequest = { showImportMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.importMidiFromFile) },
                        leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                        onClick = {
                            showImportMenu = false
                            onImportMidiClick()
                        },
                        modifier = Modifier.testTag("import_midi_menu_item")
                    )
                    DropdownMenuItem(
                        text = { Text(strings.jsonDialogTitle) },
                        leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) },
                        onClick = {
                            showImportMenu = false
                            onOpenJsonDialog()
                        },
                        modifier = Modifier.testTag("open_json_dialog_button")
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(strings.replayTour) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null) },
                        onClick = {
                            showImportMenu = false
                            onReplayTour()
                        },
                        modifier = Modifier.testTag("library_replay_tour_item")
                    )
                }
            }

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("toggle_theme_button")
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = strings.toggleTheme,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                onClick = onAddSongClick,
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .tourTarget("lib_add", tourBounds)
                    .testTag("add_song_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.addSong,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_songs_input")
                )
            }
        }
    }
}

@Composable
private fun DifficultyTabRow(
    selectedDifficulty: DifficultyLevel?,
    onSelectDifficulty: (DifficultyLevel?) -> Unit
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterPill(
            label = strings.filterAll,
            selected = selectedDifficulty == null,
            onClick = { onSelectDifficulty(null) },
            modifier = Modifier.testTag("filter_all_chip")
        )
        DifficultyLevel.entries.forEach { level ->
            FilterPill(
                label = strings.difficultyLabel(level),
                selected = selectedDifficulty == level,
                onClick = {
                    onSelectDifficulty(if (selectedDifficulty == level) null else level)
                },
                modifier = Modifier.testTag("filter_${level.name.lowercase()}_chip")
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun RepertoireRowCard(
    song: Song,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val pianoColors = LocalPianoColors.current
    var showMenu by remember { mutableStateOf(false) }

    val diffColor = when (song.difficulty) {
        DifficultyLevel.BEGINNER -> pianoColors.beginnerBadge
        DifficultyLevel.INTERMEDIATE -> pianoColors.intermediateBadge
        DifficultyLevel.ADVANCED -> pianoColors.advancedBadge
    }

    val durationSec = song.estimatedDurationSeconds
    val durationLabel = if (durationSec < 60) {
        strings.durationSeconds(durationSec)
    } else {
        strings.durationMinutes(durationSec / 60, durationSec % 60)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("song_card_${song.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Leading Score Ring or Instrument Icon
            Box(
                modifier = Modifier.size(46.dp),
                contentAlignment = Alignment.Center
            ) {
                val track = MaterialTheme.colorScheme.surfaceVariant
                val arcColor = if (song.bestScorePercent > 0) pianoColors.matchSuccess else MaterialTheme.colorScheme.outline
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = track,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    if (song.bestScorePercent > 0) {
                        drawArc(
                            color = arcColor,
                            startAngle = -90f,
                            sweepAngle = 360f * (song.bestScorePercent / 100f),
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                if (song.bestScorePercent > 0) {
                    Text(
                        text = "${song.bestScorePercent}%",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = pianoColors.matchSuccess
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Middle: Editorial Title, Composer, Subtle Inline Metadata
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = strings.localizedSongTitle(song),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.localizedSongComposer(song),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(diffColor)
                    )
                    Text(
                        text = "${strings.difficultyLabel(song.difficulty)} · ${strings.stepsCount(song.stepCount)} · $durationLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Trailing: Favorite + Context Menu + Subtle Chevron
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("favorite_song_button_${song.id}")
                ) {
                    Icon(
                        imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = strings.favorite,
                        tint = if (song.isFavorite) pianoColors.mismatchError else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("song_menu_button_${song.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = strings.editSong,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.editSong) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        if (!song.isPreset) {
                            DropdownMenuItem(
                                text = { Text(strings.deleteSong, color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
