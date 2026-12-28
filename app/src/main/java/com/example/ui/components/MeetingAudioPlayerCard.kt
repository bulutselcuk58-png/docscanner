package com.example.ui.components

import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CategoryUtilitiesColor
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private val PLAYBACK_SPEEDS = listOf(1.0f, 1.25f, 1.5f, 2.0f)

/**
 * Lifecycle-safe native MediaPlayer card for replaying recorded or imported meeting audio,
 * supporting scrubbing, +/-10s skip, speed control, and timestamp jumping.
 */
@Composable
fun MeetingAudioPlayerCard(
    audioFilePath: String,
    displayName: String,
    accent: Color = CategoryUtilitiesColor,
    seekRequest: Pair<Long, Int>? = null, // (nonce, targetMs)
    modifier: Modifier = Modifier
) {
    val fileExists = remember(audioFilePath) {
        val f = File(audioFilePath)
        f.exists() && f.length() > 0L
    }
    if (!fileExists) return

    var mediaPlayer by remember(audioFilePath) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(audioFilePath) { mutableStateOf(false) }
    var isPlaying by remember(audioFilePath) { mutableStateOf(false) }
    var durationMs by remember(audioFilePath) { mutableIntStateOf(0) }
    var positionMs by remember(audioFilePath) { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    var dragRatio by remember { mutableFloatStateOf(0f) }
    var speedIdx by remember { mutableIntStateOf(0) }
    var loadError by remember(audioFilePath) { mutableStateOf(false) }

    DisposableEffect(audioFilePath) {
        val mp = MediaPlayer()
        try {
            mp.setDataSource(audioFilePath)
            mp.setOnPreparedListener { prepared ->
                durationMs = prepared.duration.coerceAtLeast(1)
                isPrepared = true
            }
            mp.setOnCompletionListener {
                isPlaying = false
                positionMs = 0
                runCatching { it.seekTo(0) }
            }
            mp.setOnErrorListener { _, _, _ ->
                loadError = true
                isPlaying = false
                true
            }
            mp.prepareAsync()
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e("MeetingAudioPlayerCard", "Unable to prepare audio", e)
            loadError = true
            runCatching { mp.release() }
        }
        onDispose {
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
            mediaPlayer = null
        }
    }

    LaunchedEffect(isPlaying, isPrepared, isDragging) {
        while (isPlaying && isPrepared) {
            val mp = mediaPlayer
            if (mp != null && !isDragging) {
                runCatching {
                    positionMs = mp.currentPosition.coerceIn(0, durationMs.coerceAtLeast(1))
                }
            }
            delay(250L)
        }
    }

    LaunchedEffect(seekRequest?.first, isPrepared) {
        val req = seekRequest ?: return@LaunchedEffect
        val mp = mediaPlayer ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        val target = req.second.coerceIn(0, durationMs.coerceAtLeast(1))
        runCatching {
            mp.seekTo(target)
            positionMs = target
            if (!mp.isPlaying) {
                mp.start()
                isPlaying = true
            }
        }
    }

    if (loadError) return

    val currentSpeed = PLAYBACK_SPEEDS[speedIdx]
    val shownProgress = when {
        isDragging -> dragRatio
        durationMs > 0 -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("meeting_audio_player_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = displayName.ifBlank { "Toplantı Ses Kaydı" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = {
                        speedIdx = (speedIdx + 1) % PLAYBACK_SPEEDS.size
                        val nextSpeed = PLAYBACK_SPEEDS[speedIdx]
                        val mp = mediaPlayer
                        if (mp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            runCatching {
                                val params = mp.playbackParams
                                mp.playbackParams = params.setSpeed(nextSpeed)
                                if (!isPlaying) mp.pause()
                            }
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.12f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("meeting_player_speed_button")
                ) {
                    Text(
                        text = if (currentSpeed % 1f == 0f) "${currentSpeed.toInt()}x" else "${currentSpeed}x",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            Slider(
                value = shownProgress,
                enabled = isPrepared && durationMs > 0,
                onValueChange = { ratio ->
                    isDragging = true
                    dragRatio = ratio
                },
                onValueChangeFinished = {
                    val target = (dragRatio * durationMs).toInt().coerceIn(0, durationMs)
                    runCatching { mediaPlayer?.seekTo(target) }
                    positionMs = target
                    isDragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meeting_player_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shownMs = if (isDragging) (dragRatio * durationMs).toInt() else positionMs
                Text(
                    text = formatAudioDurationMs(shownMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (positionMs - 10_000).coerceAtLeast(0)
                            runCatching { mediaPlayer?.seekTo(next) }
                            positionMs = next
                        },
                        enabled = isPrepared,
                        modifier = Modifier.testTag("meeting_player_back10_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "10 saniye geri",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        onClick = {
                            val mp = mediaPlayer ?: return@Surface
                            if (!isPrepared) return@Surface
                            runCatching {
                                if (mp.isPlaying) {
                                    mp.pause()
                                    isPlaying = false
                                } else {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && currentSpeed != 1.0f) {
                                        val params = mp.playbackParams
                                        mp.playbackParams = params.setSpeed(currentSpeed)
                                    }
                                    mp.start()
                                    isPlaying = true
                                }
                            }
                        },
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("meeting_player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val next = (positionMs + 10_000).coerceAtMost(durationMs)
                            runCatching { mediaPlayer?.seekTo(next) }
                            positionMs = next
                        },
                        enabled = isPrepared,
                        modifier = Modifier.testTag("meeting_player_fwd10_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "10 saniye ileri",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = formatAudioDurationMs(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatAudioDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

fun parseTimestampToMillis(raw: String): Int? {
    val match = Regex("(\\d{1,2}):(\\d{2})(?::(\\d{2}))?").find(raw.trim()) ?: return null
    val p1 = match.groupValues[1].toIntOrNull() ?: return null
    val p2 = match.groupValues[2].toIntOrNull() ?: return null
    val p3 = match.groupValues.getOrNull(3)?.takeIf { it.isNotBlank() }?.toIntOrNull()
    val totalSeconds = if (p3 != null) p1 * 3600 + p2 * 60 + p3 else p1 * 60 + p2
    return totalSeconds * 1000
}
