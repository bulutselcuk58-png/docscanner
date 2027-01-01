package com.example

import android.media.AudioManager
import com.example.scanner.CaptureMode
import com.example.ui.components.BATCH_LOCK_SOUND_DURATION_MS
import com.example.ui.components.BATCH_LOCK_SOUND_SAMPLE_RATE_HZ
import com.example.ui.components.batchLockSoundToggleContentDescription
import com.example.ui.components.shouldAllowSoundForRingerMode
import com.example.ui.components.shouldPlayBatchEdgeLockSound
import com.example.ui.components.synthesizeBatchLockClickPcm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ScannerAudioFeedbackTest {

    @Test
    fun batchLockSoundTriggersOnlyInBatchModeWhenDetectedAndEnabled() {
        assertTrue(
            shouldPlayBatchEdgeLockSound(
                captureMode = CaptureMode.BATCH,
                isDocDetected = true,
                shouldTriggerEdgeSnap = true,
                isSoundEnabled = true
            )
        )

        CaptureMode.entries.filter { it != CaptureMode.BATCH }.forEach { mode ->
            assertFalse(
                "Expected mode $mode not to trigger batch lock sound",
                shouldPlayBatchEdgeLockSound(
                    captureMode = mode,
                    isDocDetected = true,
                    shouldTriggerEdgeSnap = true,
                    isSoundEnabled = true
                )
            )
        }

        assertFalse(
            shouldPlayBatchEdgeLockSound(
                captureMode = CaptureMode.BATCH,
                isDocDetected = true,
                shouldTriggerEdgeSnap = true,
                isSoundEnabled = false
            )
        )
        assertFalse(
            shouldPlayBatchEdgeLockSound(
                captureMode = CaptureMode.BATCH,
                isDocDetected = false,
                shouldTriggerEdgeSnap = true,
                isSoundEnabled = true
            )
        )
        assertFalse(
            shouldPlayBatchEdgeLockSound(
                captureMode = CaptureMode.BATCH,
                isDocDetected = true,
                shouldTriggerEdgeSnap = false,
                isSoundEnabled = true
            )
        )
    }

    @Test
    fun ringerModeGateRespectsSilentAndVibrateModes() {
        assertTrue(shouldAllowSoundForRingerMode(AudioManager.RINGER_MODE_NORMAL))
        assertFalse(shouldAllowSoundForRingerMode(AudioManager.RINGER_MODE_VIBRATE))
        assertFalse(shouldAllowSoundForRingerMode(AudioManager.RINGER_MODE_SILENT))
    }

    @Test
    fun synthesizedLockClickPcmIsBoundedCleanAndHasDistinctTwoStageEnergy() {
        val pcm = synthesizeBatchLockClickPcm()
        val expectedSamples = (BATCH_LOCK_SOUND_SAMPLE_RATE_HZ * BATCH_LOCK_SOUND_DURATION_MS) / 1000
        assertEquals(expectedSamples, pcm.size)

        // Starts and ends cleanly near zero to prevent pop artifacts
        assertEquals(0, pcm.first().toInt())
        assertTrue(abs(pcm.last().toInt()) < 10)

        // Bounded below clipping ceiling
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible peak amplitude", peak > 5_000)
        assertTrue("Expected headroom below clipping", peak <= (Short.MAX_VALUE * 0.85).toInt())

        // Both initial click tick (first 14 ms) and ascending confirmation ping (22–65 ms) carry clear energy
        val tickEnd = (BATCH_LOCK_SOUND_SAMPLE_RATE_HZ * 14) / 1000
        val chimeStart = (BATCH_LOCK_SOUND_SAMPLE_RATE_HZ * 22) / 1000
        val tickPeak = pcm.slice(0 until tickEnd).maxOf { abs(it.toInt()) }
        val chimePeak = pcm.slice(chimeStart until pcm.size).maxOf { abs(it.toInt()) }
        assertTrue("Expected crisp tick transient", tickPeak > 3_500)
        assertTrue("Expected distinct confirmation chime tail", chimePeak > 3_500)
    }

    @Test
    fun toggleContentDescriptionUsesClearTurkishCopy() {
        assertEquals(
            "Toplu tarama kilit sesini kapat",
            batchLockSoundToggleContentDescription(true)
        )
        assertEquals(
            "Toplu tarama kilit sesini aç",
            batchLockSoundToggleContentDescription(false)
        )
    }
}
