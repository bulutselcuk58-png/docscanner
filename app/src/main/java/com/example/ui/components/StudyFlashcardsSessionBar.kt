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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.random.Random

data class FlashcardSessionSummary(
    val totalCount: Int,
    val reviewedCount: Int,
    val knownCount: Int,
    val hardCount: Int,
    val masteryPercent: Int,
    val isComplete: Boolean
)

/**
 * Computes an ordered list of original card indices for the active filter mode,
 * optionally applying a deterministic shuffle using [shuffleSeed].
 */
fun buildFlashcardDeckOrder(
    totalCount: Int,
    masteryMap: Map<Int, Boolean>,
    mode: StudyCardFilterMode,
    isShuffled: Boolean,
    shuffleSeed: Int
): List<Int> {
    val base = filterFlashcardIndices(totalCount, masteryMap, mode)
    if (!isShuffled || base.size <= 1) return base
    return base.shuffled(Random(shuffleSeed))
}

/**
 * Summarizes review progress and mastery accuracy for the end-of-session card.
 */
fun computeFlashcardSessionSummary(
    totalCount: Int,
    masteryMap: Map<Int, Boolean>
): FlashcardSessionSummary {
    val stats = computeFlashcardProgressStats(totalCount, masteryMap)
    val reviewed = (stats.knownCount + stats.hardCount).coerceIn(0, stats.totalCount)
    val pct = if (stats.totalCount > 0) {
        ((stats.knownCount.toFloat() / stats.totalCount.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    } else {
        0
    }
    return FlashcardSessionSummary(
        totalCount = stats.totalCount,
        reviewedCount = reviewed,
        knownCount = stats.knownCount,
        hardCount = stats.hardCount,
        masteryPercent = pct,
        isComplete = stats.totalCount > 0 && reviewed >= stats.totalCount
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyFlashcardsActionControlsRow(
    isShuffled: Boolean,
    hasMasteryProgress: Boolean,
    onToggleShuffle: () -> Unit,
    onRequestResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = isShuffled,
            onClick = onToggleShuffle,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(if (isShuffled) "Karışık Açık" else "Karıştır") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("study_shuffle_toggle_chip")
        )
        if (hasMasteryProgress) {
            FilterChip(
                selected = false,
                onClick = onRequestResetProgress,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("İlerlemeyi Sıfırla") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("study_reset_progress_chip")
            )
        }
    }
}

@Composable
fun StudyFlashcardSessionSummaryCard(
    summary: FlashcardSessionSummary,
    onRetryHardCards: () -> Unit,
    onRestartDeck: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("study_session_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = if (summary.isComplete) "Oturum Tamamlandı!" else "Tur Özeti",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${summary.totalCount} karttan ${summary.reviewedCount} tanesi değerlendirildi • Başarı: %${summary.masteryPercent}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ThumbUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bildim: ${summary.knownCount}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ThumbDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Zorlandım: ${summary.hardCount}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (summary.hardCount > 0) {
                    Button(
                        onClick = onRetryHardCards,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("study_summary_retry_hard_button")
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Zorlandıklarım (${summary.hardCount})", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onRestartDeck,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("study_summary_restart_button")
                ) {
                    Text("Baştan Başla", maxLines = 1)
                }
            }
        }
    }
}
