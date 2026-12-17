package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalPianoColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun SummaryDialog(
    songTitle: String,
    elapsedSeconds: Int,
    mistakesCount: Int,
    accuracyPercent: Int,
    onReplay: () -> Unit,
    onBackToLibrary: () -> Unit
) {
    val strings = LocalStrings.current
    val pianoColors = LocalPianoColors.current
    val formattedTime = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)

    var targetAccuracy by remember { mutableIntStateOf(0) }
    LaunchedEffect(accuracyPercent) {
        targetAccuracy = accuracyPercent
    }
    val animatedAccuracy by animateIntAsState(
        targetValue = targetAccuracy,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "summaryAccuracy"
    )

    AlertDialog(
        onDismissRequest = onReplay,
        icon = {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = pianoColors.matchSuccess,
                modifier = Modifier.size(44.dp)
            )
        },
        title = {
            Text(
                text = strings.summaryTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = songTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        label = strings.summaryAccuracy,
                        value = "$animatedAccuracy%",
                        accent = pianoColors.matchSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = strings.summaryTime,
                        value = formattedTime,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = strings.summaryMistakes,
                        value = mistakesCount.toString(),
                        accent = if (mistakesCount == 0) pianoColors.matchSuccess else pianoColors.mismatchError,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onReplay,
                modifier = Modifier.height(48.dp).testTag("summary_replay_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(strings.replaySong)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onBackToLibrary,
                modifier = Modifier.height(48.dp).testTag("summary_library_button")
            ) {
                Icon(Icons.Default.LibraryMusic, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(strings.backToLibrary)
            }
        }
    )
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
