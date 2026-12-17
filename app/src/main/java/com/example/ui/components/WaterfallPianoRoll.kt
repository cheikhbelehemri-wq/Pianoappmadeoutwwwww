package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.HandPracticeSelection
import com.example.domain.model.MusicStep
import com.example.domain.model.MusicTheory
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalPianoColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

private data class KeyHorizontalMetric(
    val midi: Int,
    val xDp: Dp,
    val widthDp: Dp,
    val isBlack: Boolean
)

/**
 * Synchronized Falling-Notes Waterfall + Bottom LTR Acoustic-Styled Piano Keyboard.
 * Features realistic crimson keybed felt, 1-to-1 horizontal alignment, physical key width calibration,
 * and vertical swipe-to-rewind scrubbing.
 */
@Composable
fun WaterfallPianoRoll(
    steps: List<MusicStep>,
    currentStepIndex: Int,
    handSelection: HandPracticeSelection,
    startMidi: Int,
    endMidi: Int,
    keyWidthScale: Float,
    targetNotes: Set<Int>,
    matchedChordNotes: Set<Int>,
    flashingGreenNotes: Set<Int>,
    flashingErrorNotes: Set<Int>,
    showNoteLabels: Boolean,
    onKeyPressed: (Int) -> Unit,
    onScrubToStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    keyboardHeight: Dp = 148.dp
) {
    val strings = LocalStrings.current
    val pianoColors = LocalPianoColors.current
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    val rightBarColor = pianoColors.rightHandAccent
    val leftBarColor = pianoColors.leftHandAccent

    val idleWhiteBrush = remember(pianoColors.whiteKeyIdle) {
        Brush.verticalGradient(
            listOf(Color(0xFFE7E4DC), pianoColors.whiteKeyIdle, Color(0xFFEFEDE7))
        )
    }
    val idleBlackBrush = remember {
        Brush.verticalGradient(
            listOf(Color(0xFF23262F), Color(0xFF101116))
        )
    }
    val hitPulseAlpha by animateFloatAsState(
        targetValue = if (flashingGreenNotes.isNotEmpty()) 0.36f else 0f,
        animationSpec = tween(durationMillis = if (flashingGreenNotes.isNotEmpty()) 70 else 240),
        label = "hitPulseAlpha"
    )

    val stepBeatOffsets = remember(steps) {
        val offsets = FloatArray(steps.size)
        var acc = 0f
        for (i in steps.indices) {
            offsets[i] = acc
            acc += steps[i].durationBeats
        }
        offsets
    }

    val currentTargetBeat = stepBeatOffsets.getOrElse(currentStepIndex) { 0f }

    var isDraggingWaterfall by remember { mutableStateOf(false) }
    var dragPreviewStepIndex by remember(currentStepIndex) { mutableStateOf(currentStepIndex) }
    var cumulativeDragPx by remember { mutableFloatStateOf(0f) }

    val animatedBeatPos by animateFloatAsState(
        targetValue = if (isDraggingWaterfall) {
            stepBeatOffsets.getOrElse(dragPreviewStepIndex) { currentTargetBeat }
        } else {
            currentTargetBeat
        },
        animationSpec = tween(durationMillis = if (isDraggingWaterfall) 40 else 210),
        label = "waterfallBeatScroll"
    )

    val whiteMidis = remember(startMidi, endMidi) {
        (startMidi..endMidi).filter { !MusicTheory.isBlackKey(it) }
    }
    val blackMidisWithIndex = remember(startMidi, endMidi) {
        val list = mutableListOf<Pair<Int, Int>>()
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0B0E))
        ) {
            val baseFitWidth = if (whiteMidis.isNotEmpty()) maxWidth / whiteMidis.size else 44.dp
            val whiteKeyWidth = (maxOf(32.dp, baseFitWidth) * keyWidthScale).coerceIn(26.dp, 82.dp)
            val blackKeyWidth = whiteKeyWidth * 0.60f
            val blackKeyHeight = keyboardHeight * 0.60f
            val feltHeight = 3.dp
            val totalKeyboardWidth = whiteKeyWidth * whiteMidis.size
            val waterfallHeight = (maxHeight - keyboardHeight - feltHeight).coerceAtLeast(100.dp)

            val metricsMap = remember(startMidi, endMidi, whiteKeyWidth) {
                val map = HashMap<Int, KeyHorizontalMetric>()
                var wIdx = 0
                for (midi in startMidi..endMidi) {
                    if (!MusicTheory.isBlackKey(midi)) {
                        map[midi] = KeyHorizontalMetric(
                            midi = midi,
                            xDp = whiteKeyWidth * wIdx,
                            widthDp = whiteKeyWidth,
                            isBlack = false
                        )
                        wIdx++
                    }
                }
                for ((midi, precedingWhiteIdx) in blackMidisWithIndex) {
                    val x = whiteKeyWidth * (precedingWhiteIdx + 1) - (blackKeyWidth / 2f)
                    map[midi] = KeyHorizontalMetric(
                        midi = midi,
                        xDp = x,
                        widthDp = blackKeyWidth,
                        isBlack = true
                    )
                }
                map
            }

            LaunchedEffect(targetNotes, totalKeyboardWidth, maxWidth) {
                val primaryTarget = targetNotes.firstOrNull() ?: return@LaunchedEffect
                val metric = metricsMap[primaryTarget] ?: return@LaunchedEffect
                val keyCenterPx = with(density) { (metric.xDp + metric.widthDp / 2f).toPx() }
                val viewportPx = with(density) { maxWidth.toPx() }
                if (totalKeyboardWidth > maxWidth) {
                    val maxScrollPx = with(density) { (totalKeyboardWidth - maxWidth).toPx() }.coerceAtLeast(0f)
                    val desired = (keyCenterPx - viewportPx * 0.5f).coerceIn(0f, maxScrollPx).toInt()
                    scrollState.animateScrollTo(desired)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
            ) {
                Column(modifier = Modifier.width(totalKeyboardWidth).fillMaxHeight()) {
                    // 1. Falling Notes Waterfall Area
                    Box(
                        modifier = Modifier
                            .width(totalKeyboardWidth)
                            .height(waterfallHeight)
                            .pointerInput(steps.size, currentStepIndex) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        isDraggingWaterfall = true
                                        dragPreviewStepIndex = currentStepIndex
                                        cumulativeDragPx = 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        cumulativeDragPx += dragAmount
                                        val stepDelta = (cumulativeDragPx / 44f).roundToInt()
                                        dragPreviewStepIndex = (currentStepIndex + stepDelta)
                                            .coerceIn(0, (steps.size - 1).coerceAtLeast(0))
                                    },
                                    onDragEnd = {
                                        val target = dragPreviewStepIndex
                                        isDraggingWaterfall = false
                                        cumulativeDragPx = 0f
                                        onScrubToStep(target)
                                    },
                                    onDragCancel = {
                                        isDraggingWaterfall = false
                                        cumulativeDragPx = 0f
                                    }
                                )
                            }
                            .testTag("waterfall_roll_canvas")
                    ) {
                        val pixelsPerBeatDp = 64.dp

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val hitLineY = size.height - 2.dp.toPx()
                            val pxPerBeat = pixelsPerBeatDp.toPx()
                            val pillCorner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            val padPx = 2.dp.toPx()
                            val borderStroke = Stroke(width = 1.5.dp.toPx())
                            val guideStroke = 1.dp.toPx()
                            val minBarHeightPx = 20.dp.toPx()

                            for (midi in startMidi..endMidi) {
                                val metric = metricsMap[midi] ?: continue
                                val xPx = metric.xDp.toPx()
                                val wPx = metric.widthDp.toPx()
                                if (metric.isBlack) {
                                    drawRect(
                                        color = Color(0xFF0E1015),
                                        topLeft = Offset(xPx, 0f),
                                        size = Size(wPx, hitLineY)
                                    )
                                } else if (midi % 12 == 0) {
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.06f),
                                        start = Offset(xPx, 0f),
                                        end = Offset(xPx, hitLineY),
                                        strokeWidth = guideStroke
                                    )
                                }
                            }

                            if (hitPulseAlpha > 0.01f) {
                                drawLine(
                                    color = pianoColors.matchSuccess.copy(alpha = hitPulseAlpha),
                                    start = Offset(0f, hitLineY),
                                    end = Offset(size.width, hitLineY),
                                    strokeWidth = 3.dp.toPx()
                                )
                            }

                            val activeIndex = if (isDraggingWaterfall) dragPreviewStepIndex else currentStepIndex

                            for (i in steps.indices) {
                                val step = steps[i]
                                val startBeat = stepBeatOffsets[i]
                                val durBeats = step.durationBeats.coerceAtLeast(0.45f)

                                val bottomY = hitLineY - (startBeat - animatedBeatPos) * pxPerBeat
                                val barHeightPx = (durBeats * pxPerBeat * 0.84f).coerceAtLeast(minBarHeightPx)
                                val topY = bottomY - barHeightPx

                                if (bottomY < -20f || topY > size.height + 20f) continue

                                val isCurrent = i == activeIndex
                                val isPast = i < activeIndex

                                fun drawNotePill(midi: Int, isRightHand: Boolean) {
                                    val metric = metricsMap[midi] ?: return
                                    val x = metric.xDp.toPx() + padPx
                                    val w = (metric.widthDp.toPx() - padPx * 2).coerceAtLeast(8f)

                                    val isHitMatched = midi in flashingGreenNotes || (isCurrent && midi in matchedChordNotes)
                                    val baseColor = when {
                                        isHitMatched -> pianoColors.matchSuccess
                                        isRightHand -> rightBarColor
                                        else -> leftBarColor
                                    }
                                    val alpha = when {
                                        isPast -> 0.22f
                                        isCurrent -> 1f
                                        else -> 0.88f
                                    }

                                    drawRoundRect(
                                        color = baseColor.copy(alpha = alpha),
                                        topLeft = Offset(x, topY),
                                        size = Size(w, barHeightPx),
                                        cornerRadius = pillCorner
                                    )

                                    if (isCurrent) {
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.85f),
                                            topLeft = Offset(x, topY),
                                            size = Size(w, barHeightPx),
                                            cornerRadius = pillCorner,
                                            style = borderStroke
                                        )
                                    }
                                }

                                if (handSelection == HandPracticeSelection.BOTH || handSelection == HandPracticeSelection.LEFT_ONLY) {
                                    step.leftMidiNotes.forEach { drawNotePill(it, isRightHand = false) }
                                }
                                if (handSelection == HandPracticeSelection.BOTH || handSelection == HandPracticeSelection.RIGHT_ONLY) {
                                    step.rightMidiNotes.forEach { drawNotePill(it, isRightHand = true) }
                                }
                            }
                        }

                        if (showNoteLabels) {
                            val activeIndex = if (isDraggingWaterfall) dragPreviewStepIndex else currentStepIndex
                            val step = steps.getOrNull(activeIndex)
                            if (step != null) {
                                val stepNotes = step.activeNotesFor(handSelection).ifEmpty { step.midiNotes }
                                stepNotes.forEach { midi ->
                                    val metric = metricsMap[midi]
                                    if (metric != null && metric.widthDp >= 24.dp) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = metric.xDp, y = waterfallHeight - 26.dp)
                                                .width(metric.widthDp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = MusicTheory.midiToNoteName(midi),
                                                fontFamily = MonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isDraggingWaterfall && steps.isNotEmpty()) {
                            Surface(
                                color = Color(0xD914161B),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                            ) {
                                Text(
                                    text = strings.scrubStep(dragPreviewStepIndex + 1, steps.size),
                                    fontFamily = MonoFontFamily,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Realistic Acoustic Crimson Keybed Felt Strip
                    Box(
                        modifier = Modifier
                            .width(totalKeyboardWidth)
                            .height(feltHeight)
                            .background(pianoColors.keybedFelt)
                    )

                    // 2. Bottom Aligned Acoustic-Styled Piano Keyboard
                    Box(
                        modifier = Modifier
                            .width(totalKeyboardWidth)
                            .height(keyboardHeight)
                            .background(Color(0xFF0A0B0E))
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            whiteMidis.forEach { midi ->
                                val isGreen = midi in flashingGreenNotes || midi in matchedChordNotes
                                val isError = midi in flashingErrorNotes
                                val isTarget = midi in targetNotes
                                val isRightTarget = steps.getOrNull(currentStepIndex)?.rightMidiNotes?.contains(midi) == true
                                val targetColor = if (isRightTarget) rightBarColor else leftBarColor

                                val desiredBg = when {
                                    isGreen -> pianoColors.matchSuccess
                                    isError -> pianoColors.mismatchError
                                    isTarget -> targetColor
                                    else -> pianoColors.whiteKeyIdle
                                }
                                val bgColor by animateColorAsState(desiredBg, tween(110), label = "rollWhiteKey")
                                val keyDipPx by animateFloatAsState(
                                    targetValue = if (isGreen) 4f else 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                    label = "whiteKeyDip"
                                )

                                val keyModifier = Modifier
                                    .width(whiteKeyWidth)
                                    .fillMaxHeight()
                                    .padding(horizontal = 0.8.dp)
                                    .graphicsLayer { translationY = keyDipPx }
                                    .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                                    .let { mod ->
                                        if (!isTarget && !isGreen && !isError) {
                                            mod.background(idleWhiteBrush)
                                        } else {
                                            mod.background(bgColor)
                                        }
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = androidx.compose.material3.ripple(bounded = true)
                                    ) { onKeyPressed(midi) }
                                    .testTag("piano_key_${MusicTheory.midiToNoteName(midi)}")

                                Box(
                                    modifier = keyModifier,
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    if (showNoteLabels) {
                                        Text(
                                            text = MusicTheory.midiToNoteName(midi),
                                            fontFamily = MonoFontFamily,
                                            fontSize = if (whiteKeyWidth < 36.dp) 9.sp else 11.sp,
                                            fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isTarget || isGreen || isError) Color.White else Color(0xFF52545C),
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        blackMidisWithIndex.forEach { (midi, precedingWhiteIdx) ->
                            val isGreen = midi in flashingGreenNotes || midi in matchedChordNotes
                            val isError = midi in flashingErrorNotes
                            val isTarget = midi in targetNotes
                            val isRightTarget = steps.getOrNull(currentStepIndex)?.rightMidiNotes?.contains(midi) == true
                            val targetColor = if (isRightTarget) rightBarColor else leftBarColor

                            val desiredBg = when {
                                isGreen -> pianoColors.matchSuccess
                                isError -> pianoColors.mismatchError
                                isTarget -> targetColor
                                else -> pianoColors.blackKeyIdle
                            }
                            val bgColor by animateColorAsState(desiredBg, tween(110), label = "rollBlackKey")
                            val blackDipPx by animateFloatAsState(
                                targetValue = if (isGreen) 3f else 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "blackKeyDip"
                            )
                            val xOffset = whiteKeyWidth * (precedingWhiteIdx + 1) - (blackKeyWidth / 2f)

                            val blackModifier = Modifier
                                .offset(x = xOffset)
                                .width(blackKeyWidth)
                                .height(blackKeyHeight)
                                .graphicsLayer { translationY = blackDipPx }
                                .shadow(4.dp, RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                                .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                                .let { mod ->
                                    if (!isTarget && !isGreen && !isError) {
                                        mod.background(idleBlackBrush)
                                    } else {
                                        mod.background(bgColor)
                                    }
                                }
                                .border(
                                    width = if (isTarget || isGreen) 1.dp else 0.5.dp,
                                    color = if (isTarget || isGreen) Color.White.copy(alpha = 0.85f) else Color(0xFF2D303B),
                                    shape = RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = androidx.compose.material3.ripple(bounded = true, color = Color.White)
                                ) { onKeyPressed(midi) }
                                .testTag("piano_key_${MusicTheory.midiToNoteName(midi)}")

                            Box(
                                modifier = blackModifier,
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (showNoteLabels && blackKeyWidth >= 22.dp) {
                                    Text(
                                        text = MusicTheory.midiToNoteName(midi).replace("#", "♯"),
                                        fontFamily = MonoFontFamily,
                                        fontSize = 8.sp,
                                        color = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
