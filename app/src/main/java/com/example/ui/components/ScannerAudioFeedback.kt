package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.view.KeyEvent
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.scanner.CaptureMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

const val BATCH_LOCK_SOUND_SAMPLE_RATE_HZ = 44100
const val BATCH_LOCK_SOUND_DURATION_MS = 68

enum class BatchLockSoundStyle(val label: String) {
    CRISP_TICK("Keskin Tık"),
    SOFT_CHIME("Yumuşak Çın"),
    DOUBLE_LOCK("Çift Kilit")
}

enum class BatchLockSoundVolume(val label: String, val gain: Float) {
    LOW("Düşük", 0.36f),
    MEDIUM("Orta", 0.72f),
    HIGH("Yüksek", 1.0f)
}

/**
 * Returns true only when the device ringer mode permits non-media confirmation sound cues.
 */
fun shouldAllowSoundForRingerMode(ringerMode: Int): Boolean =
    ringerMode == AudioManager.RINGER_MODE_NORMAL

/**
 * Pure gate determining whether the distinct batch document-lock audio click should play
 * alongside the existing edge-lock haptic vibration.
 */
fun shouldPlayBatchEdgeLockSound(
    captureMode: CaptureMode,
    isDocDetected: Boolean,
    shouldTriggerEdgeSnap: Boolean,
    isSoundEnabled: Boolean
): Boolean = isSoundEnabled &&
    isDocDetected &&
    shouldTriggerEdgeSnap &&
    captureMode == CaptureMode.BATCH

/**
 * Pure JVM-testable gate for physical volume-button shutter capture on the camera viewfinder.
 */
fun shouldInterceptVolumeKeyForCapture(
    nativeKeyCode: Int,
    isCapturing: Boolean,
    hasError: Boolean,
    hasModalOpen: Boolean
): Boolean {
    if (isCapturing || hasError || hasModalOpen) return false
    return nativeKeyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
        nativeKeyCode == KeyEvent.KEYCODE_VOLUME_UP
}

fun batchLockSoundToggleContentDescription(isSoundEnabled: Boolean): String =
    if (isSoundEnabled) {
        "Toplu tarama kilit sesini kapat"
    } else {
        "Toplu tarama kilit sesini aç"
    }

/**
 * Synthesizes a crisp, zero-asset success lock click in signed 16-bit mono PCM.
 * Supports three distinct acoustic styles while keeping defaults identical to the original
 * ascending E6 -> A6 lock click. Sample ends cleanly at zero to eliminate pop artifacts.
 */
fun synthesizeBatchLockClickPcm(
    sampleRateHz: Int = BATCH_LOCK_SOUND_SAMPLE_RATE_HZ,
    durationMs: Int = BATCH_LOCK_SOUND_DURATION_MS,
    style: BatchLockSoundStyle = BatchLockSoundStyle.CRISP_TICK
): ShortArray {
    val safeRate = sampleRateHz.coerceAtLeast(8000)
    val safeDurationMs = durationMs.coerceIn(30, 150)
    val sampleCount = ((safeRate.toLong() * safeDurationMs) / 1000L).toInt().coerceAtLeast(1)
    val output = ShortArray(sampleCount)
    val twoPi = 2.0 * PI
    val fadeOutSeconds = 0.003

    for (i in 0 until sampleCount) {
        val t = i.toDouble() / safeRate.toDouble()
        val remaining = (sampleCount - 1 - i).toDouble() / safeRate.toDouble()
        var sample = 0.0

        when (style) {
            BatchLockSoundStyle.CRISP_TICK -> {
                if (t <= 0.014) {
                    val attack = (t / 0.0012).coerceIn(0.0, 1.0)
                    val env = attack * exp(-t / 0.0032)
                    val tick = sin(twoPi * 2650.0 * t) + 0.18 * sin(twoPi * 5300.0 * t)
                    sample += 0.36 * env * tick
                }
                if (t in 0.008..0.038) {
                    val tau = t - 0.008
                    val attack = (tau / 0.0020).coerceIn(0.0, 1.0)
                    val env = attack * exp(-tau / 0.0105)
                    sample += 0.28 * env * sin(twoPi * 1318.51 * tau)
                }
                if (t >= 0.022) {
                    val tau = t - 0.022
                    val attack = (tau / 0.0025).coerceIn(0.0, 1.0)
                    val env = attack * exp(-tau / 0.0155)
                    sample += 0.32 * env * sin(twoPi * 1760.0 * tau)
                }
            }
            BatchLockSoundStyle.SOFT_CHIME -> {
                if (t <= 0.045) {
                    val attack = (t / 0.0040).coerceIn(0.0, 1.0)
                    val env = attack * exp(-t / 0.016)
                    sample += 0.38 * env * sin(twoPi * 1046.50 * t)
                }
                if (t >= 0.012) {
                    val tau = t - 0.012
                    val attack = (tau / 0.0045).coerceIn(0.0, 1.0)
                    val env = attack * exp(-tau / 0.021)
                    sample += 0.34 * env * (sin(twoPi * 1567.98 * tau) + 0.12 * sin(twoPi * 3135.96 * tau))
                }
            }
            BatchLockSoundStyle.DOUBLE_LOCK -> {
                if (t <= 0.018) {
                    val attack = (t / 0.0010).coerceIn(0.0, 1.0)
                    val env = attack * exp(-t / 0.0038)
                    sample += 0.44 * env * (sin(twoPi * 2200.0 * t) + 0.22 * sin(twoPi * 4400.0 * t))
                }
                if (t >= 0.030) {
                    val tau = t - 0.030
                    val attack = (tau / 0.0010).coerceIn(0.0, 1.0)
                    val env = attack * exp(-tau / 0.0055)
                    sample += 0.48 * env * (sin(twoPi * 2960.0 * tau) + 0.2 * sin(twoPi * 5920.0 * tau))
                }
            }
        }

        val endFade = (remaining / fadeOutSeconds).coerceIn(0.0, 1.0)
        val clamped = (sample * endFade).coerceIn(-0.82, 0.82)
        output[i] = (clamped * Short.MAX_VALUE).roundToInt().toShort()
    }
    return output
}

/**
 * Lightweight reusable static-buffer player for the batch scanning document-lock click sound.
 * Respects device ringer mode (silent/vibrate), supports live style & volume selection,
 * requires zero permissions or bundled audio files, and falls back cleanly to system click feedback.
 */
class BatchLockSoundPlayer(private val appContext: Context) {
    private val lock = Any()
    @Volatile
    private var audioTrack: AudioTrack? = null
    @Volatile
    private var currentStyle: BatchLockSoundStyle = BatchLockSoundStyle.CRISP_TICK
    @Volatile
    private var currentVolume: BatchLockSoundVolume = BatchLockSoundVolume.MEDIUM
    @Volatile
    private var isReleased = false

    fun prepare(
        style: BatchLockSoundStyle = currentStyle,
        volume: BatchLockSoundVolume = currentVolume
    ) {
        if (isReleased) return
        val existingReady = synchronized(lock) {
            currentVolume = volume
            audioTrack?.let { track ->
                if (currentStyle == style && track.state == AudioTrack.STATE_INITIALIZED) {
                    runCatching { track.setVolume(volume.gain) }
                    true
                } else {
                    false
                }
            } ?: false
        }
        if (existingReady) return

        val pcm = synthesizeBatchLockClickPcm(style = style)
        val byteSize = pcm.size * 2
        val created = runCatching {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(BATCH_LOCK_SOUND_SAMPLE_RATE_HZ)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
                .also { track ->
                    val written = track.write(pcm, 0, pcm.size)
                    if (written <= 0) {
                        track.release()
                        error("AudioTrack static write returned $written")
                    }
                    track.setVolume(volume.gain)
                }
        }.getOrNull()

        val oldTrack = synchronized(lock) {
            if (isReleased) {
                runCatching { created?.release() }
                return
            }
            val prev = audioTrack
            audioTrack = created
            currentStyle = style
            currentVolume = volume
            prev
        }
        runCatching {
            oldTrack?.stop()
            oldTrack?.release()
        }
    }

    fun playLockClick(fallbackView: View? = null) {
        if (isReleased) return
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && !shouldAllowSoundForRingerMode(audioManager.ringerMode)) {
            return
        }
        val playedStatic = synchronized(lock) {
            val track = audioTrack
            if (isReleased || track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                false
            } else {
                runCatching {
                    track.setVolume(currentVolume.gain)
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.reloadStaticData()
                    track.play()
                }.isSuccess
            }
        }
        if (!playedStatic) {
            runCatching {
                fallbackView?.playSoundEffect(SoundEffectConstants.CLICK)
            }
        }
    }

    fun release() {
        val toRelease = synchronized(lock) {
            isReleased = true
            audioTrack.also { audioTrack = null }
        }
        runCatching {
            toRelease?.stop()
            toRelease?.release()
        }
    }
}

@Composable
fun rememberBatchLockSoundPlayer(
    style: BatchLockSoundStyle = BatchLockSoundStyle.CRISP_TICK,
    volume: BatchLockSoundVolume = BatchLockSoundVolume.MEDIUM
): BatchLockSoundPlayer {
    val context = LocalContext.current
    val player = remember(context.applicationContext) {
        BatchLockSoundPlayer(context.applicationContext)
    }
    LaunchedEffect(player, style, volume) {
        withContext(Dispatchers.Default) {
            player.prepare(style = style, volume = volume)
        }
    }
    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }
    return player
}
