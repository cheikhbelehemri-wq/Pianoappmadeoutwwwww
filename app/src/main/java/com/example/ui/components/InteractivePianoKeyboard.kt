package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.MusicTheory
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalPianoColors
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun InteractivePianoKeyboard(
    startMidi: Int,
    endMidi: Int,
    targetNotes: Set<Int>,
    nextNotes: Set<Int>,
    matchedChordNotes: Set<Int>,
    flashingGreenNotes: Set<Int>,
    flashingErrorNotes: Set<Int>,
    showNoteLabels: Boolean,
    onKeyPressed: (Int) -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: Dp = 210.dp,
    minWhiteKeyWidth: Dp = 48.dp,
    showScrollControls: Boolean = true
) {
    val strings = LocalStrings.current
    val pianoColors = LocalPianoColors.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val whiteMidis = remember(startMidi, endMidi) {
        (startMidi..endMidi).filter { !MusicTheory.isBlackKey(it) }
    }
    val blackMidisWithIndex = remember(startMidi, endMidi) {
        val list = mutableListOf<Pair<Int, Int>>() // midi to index of preceding white key
        var whiteIdx = -1
        for (midi in startMidi..endMidi) {
            if (!MusicTheory.isBlackKey(midi)) {
                whiteIdx++
            } else if (whiteIdx >= 0) {
                list += midi to whiteIdx
            }
        }
        list
    }

    // Force strictly LTR layout for the piano keyboard regardless of Arabic RTL app locale
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(6.dp)
            ) {
                val fitWidth = if (whiteMidis.isNotEmpty()) maxWidth / whiteMidis.size else minWhiteKeyWidth
                val whiteKeyWidth = maxOf(minWhiteKeyWidth, fitWidth)
                val blackKeyWidth = whiteKeyWidth * 0.62f
                val blackKeyHeight = keyHeight * 0.60f
                val totalKeyboardWidth = whiteKeyWidth * whiteMidis.size

                // Auto-scroll gently to keep target key visible when overflowing horizontally
                LaunchedEffect(targetNotes, totalKeyboardWidth, maxWidth) {
                    val primaryTarget = targetNotes.firstOrNull() ?: return@LaunchedEffect
                    val whitePos = whiteMidis.indexOfFirst { it >= primaryTarget }
                        .takeIf { it >= 0 } ?: 0
                    val keyCenterPx = with(density) { (whiteKeyWidth * whitePos).toPx() }
                    val viewportPx = with(density) { maxWidth.toPx() }
                    val desiredScroll = (keyCenterPx - viewportPx * 0.4f).toInt().coerceAtLeast(0)
                    if (totalKeyboardWidth > maxWidth) {
                        scrollState.animateScrollTo(desiredScroll)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyHeight)
                        .horizontalScroll(scrollState)
                ) {
                    Box(modifier = Modifier.width(totalKeyboardWidth).fillMaxHeight()) {
                        // White Keys Layer
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            whiteMidis.forEach { midi ->
                                val isGreen = midi in flashingGreenNotes || midi in matchedChordNotes
                                val isError = midi in flashingErrorNotes
                                val isTarget = midi in targetNotes
                                val isNext = midi in nextNotes && !isTarget

                                val targetBg = when {
                                    isGreen -> pianoColors.matchSuccess
                                    isError -> pianoColors.mismatchError
                                    isTarget -> pianoColors.targetKey
                                    isNext -> pianoColors.nextKeyTint
                                    else -> pianoColors.whiteKeyIdle
                                }
                                val bgColor by animateColorAsState(
                                    targetValue = targetBg,
                                    animationSpec = tween(140),
                                    label = "whiteKeyBg"
                                )

                                Box(
                                    modifier = Modifier
                                        .width(whiteKeyWidth)
                                        .fillMaxHeight()
                                        .padding(horizontal = 1.5.dp)
                                        .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp, topStart = 4.dp, topEnd = 4.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (isTarget || isGreen || isError) 2.dp else 1.dp,
                                            color = when {
                                                isGreen -> Color.White
                                                isError -> pianoColors.mismatchError
                                                isTarget -> Color.White.copy(alpha = 0.85f)
                                                else -> pianoColors.whiteKeyBorder
                                            },
                                            shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp, topStart = 4.dp, topEnd = 4.dp)
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = androidx.compose.material3.ripple(bounded = true)
                                        ) { onKeyPressed(midi) }
                                        .testTag("piano_key_${MusicTheory.midiToNoteName(midi)}"),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    // Dashed indicator for upcoming next note
                                    if (isNext && !isGreen && !isError) {
                                        val borderColor = pianoColors.nextKeyBorder
                                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                            drawRoundRect(
                                                color = borderColor,
                                                cornerRadius = CornerRadius(14f, 14f),
                                                style = Stroke(
                                                    width = 4f,
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                                )
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    ) {
                                        if (isTarget || isNext) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isTarget) 8.dp else 6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isTarget) Color.White
                                                        else pianoColors.nextKeyBorder
                                                    )
                                            )
                                        }
                                        if (showNoteLabels) {
                                            val labelColor = when {
                                                isTarget || isGreen || isError -> Color.White
                                                isNext -> MaterialTheme.colorScheme.onSurface
                                                else -> Color(0xFF334155)
                                            }
                                            Text(
                                                text = MusicTheory.midiToNoteName(midi),
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Medium,
                                                color = labelColor,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Black Keys Overlay Layer
                        blackMidisWithIndex.forEach { (midi, precedingWhiteIdx) ->
                            val isGreen = midi in flashingGreenNotes || midi in matchedChordNotes
                            val isError = midi in flashingErrorNotes
                            val isTarget = midi in targetNotes
                            val isNext = midi in nextNotes && !isTarget

                            val targetBg = when {
                                isGreen -> pianoColors.matchSuccess
                                isError -> pianoColors.mismatchError
                                isTarget -> pianoColors.targetKey
                                isNext -> pianoColors.nextKeyBorder.copy(alpha = 0.72f)
                                else -> pianoColors.blackKeyIdle
                            }
                            val bgColor by animateColorAsState(
                                targetValue = targetBg,
                                animationSpec = tween(140),
                                label = "blackKeyBg"
                            )

                            val xOffset = whiteKeyWidth * (precedingWhiteIdx + 1) - (blackKeyWidth / 2f)

                            Box(
                                modifier = Modifier
                                    .offset(x = xOffset)
                                    .width(blackKeyWidth)
                                    .height(blackKeyHeight)
                                    .shadow(6.dp, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                    .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                    .background(bgColor)
                                    .border(
                                        width = if (isTarget || isNext || isGreen || isError) 1.5.dp else 1.dp,
                                        color = when {
                                            isTarget || isGreen -> Color.White
                                            isError -> pianoColors.mismatchError
                                            isNext -> pianoColors.nextKeyBorder
                                            else -> Color(0xFF334155)
                                        },
                                        shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = androidx.compose.material3.ripple(bounded = true, color = Color.White)
                                    ) { onKeyPressed(midi) }
                                    .testTag("piano_key_${MusicTheory.midiToNoteName(midi)}"),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (showNoteLabels) {
                                    Text(
                                        text = MusicTheory.midiToNoteName(midi).replace("#", "♯"),
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showScrollControls) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    scrollState.animateScrollTo((scrollState.value - 240).coerceAtLeast(0))
                                }
                            },
                            modifier = Modifier.testTag("piano_scroll_left_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = strings.scrollKeyboardLeft
                            )
                        }
                    }

                    Text(
                        text = "${MusicTheory.midiToNoteName(startMidi)} — ${MusicTheory.midiToNoteName(endMidi)}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    scrollState.animateScrollTo(scrollState.value + 240)
                                }
                            },
                            modifier = Modifier.testTag("piano_scroll_right_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = strings.scrollKeyboardRight
                            )
                        }
                    }
                }
            }
        }
    }
}
