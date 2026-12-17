package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.HandPracticeSelection
import com.example.domain.model.SessionFlowMode
import com.example.domain.model.Song
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalPianoColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun SongSetupScreen(
    song: Song,
    onBack: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onContinue: (SessionFlowMode, HandPracticeSelection) -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalStrings.current
    var flowMode by remember(song.id) { mutableStateOf(SessionFlowMode.LEARN) }
    var leftEnabled by remember(song.id) { mutableStateOf(song.hasLeftHandNotes) }
    var rightEnabled by remember(song.id) { mutableStateOf(true) }

    val pianoColors = LocalPianoColors.current
    val rightHandColor = pianoColors.rightHandAccent
    val leftHandColor = pianoColors.leftHandAccent

    val handSelection = when {
        leftEnabled && rightEnabled -> HandPracticeSelection.BOTH
        leftEnabled -> HandPracticeSelection.LEFT_ONLY
        else -> HandPracticeSelection.RIGHT_ONLY
    }

    val animatedScore by animateFloatAsState(
        targetValue = (song.bestScorePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "bestScoreArc"
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top bar: Borderless Back & Favorite
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("setup_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }

                    IconButton(
                        onClick = { onToggleFavorite(song) },
                        modifier = Modifier.testTag("setup_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = strings.favorite,
                            tint = if (song.isFavorite) pianoColors.mismatchError else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                val displayTitle = strings.localizedSongTitle(song)
                val displayComposer = strings.localizedSongComposer(song)

                // Circular Composer / Piece Medallion (clean hairline ring)
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero_1797513310112),
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = displayComposer,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                // Learn vs Freeplay Segmented Pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ModeTabButton(
                            label = strings.modeLearn,
                            icon = Icons.Default.School,
                            selected = flowMode == SessionFlowMode.LEARN,
                            onClick = { flowMode = SessionFlowMode.LEARN },
                            modifier = Modifier.weight(1f).testTag("setup_mode_learn")
                        )
                        ModeTabButton(
                            label = strings.modeFreeplay,
                            icon = Icons.Default.MusicNote,
                            selected = flowMode == SessionFlowMode.FREEPLAY,
                            onClick = { flowMode = SessionFlowMode.FREEPLAY },
                            modifier = Modifier.weight(1f).testTag("setup_mode_freeplay")
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Circular Best Score Gauge
                Box(
                    modifier = Modifier.size(152.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    val ringColor = if (song.bestScorePercent > 0) pianoColors.matchSuccess else MaterialTheme.colorScheme.outline
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedScore,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.bestScoreLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (song.bestScorePercent > 0) "${song.bestScorePercent}%" else "--%",
                            fontFamily = MonoFontFamily,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (song.bestScorePercent > 0) pianoColors.matchSuccess else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Left & Right Hand Tactile Selector Tiles
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HandToggleCard(
                            title = strings.leftHand,
                            subtitle = if (!song.hasLeftHandNotes) strings.handUnavailable else if (leftEnabled) strings.handActive else strings.handOff,
                            enabled = leftEnabled && song.hasLeftHandNotes,
                            available = song.hasLeftHandNotes,
                            accentColor = leftHandColor,
                            mirrorHand = true,
                            onClick = {
                                if (!song.hasLeftHandNotes) return@HandToggleCard
                                if (leftEnabled && !rightEnabled) {
                                    rightEnabled = true
                                }
                                leftEnabled = !leftEnabled
                            },
                            modifier = Modifier.weight(1f).testTag("setup_left_hand_card")
                        )

                        HandToggleCard(
                            title = strings.rightHand,
                            subtitle = if (rightEnabled) strings.handActive else strings.handOff,
                            enabled = rightEnabled,
                            available = true,
                            accentColor = rightHandColor,
                            mirrorHand = false,
                            onClick = {
                                if (rightEnabled && !leftEnabled) {
                                    if (song.hasLeftHandNotes) {
                                        leftEnabled = true
                                        rightEnabled = false
                                    }
                                } else {
                                    rightEnabled = !rightEnabled
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("setup_right_hand_card")
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = { onContinue(flowMode, handSelection) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("setup_continue_button")
                ) {
                    Text(
                        text = strings.continueToPlay,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shape = RoundedCornerShape(11.dp),
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HandToggleCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    available: Boolean,
    accentColor: Color,
    mirrorHand: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (enabled) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (enabled) 1.5.dp else 1.dp,
            color = if (enabled) accentColor else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(98.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = available, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (enabled) Icons.Default.PanTool else Icons.Default.BackHand,
                contentDescription = title,
                tint = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer { scaleX = if (mirrorHand) -1f else 1f }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            )
        }
    }
}
