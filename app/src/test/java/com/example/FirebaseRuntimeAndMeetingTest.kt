package com.example

import com.example.core.FirebaseRuntimeHelper
import com.example.ui.screens.formatMeetingAudioDisplayName
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseRuntimeAndMeetingTest {

    @Test
    fun `maps uninitialized FirebaseApp error to clear Turkish AI message`() {
        val ex = IllegalStateException(
            "Default FirebaseApp is not initialized in this process com.aistudio.belgetara.kmtzqr. Make sure to call FirebaseApp.initializeApp(Context) first."
        )
        val msg = FirebaseRuntimeHelper.friendlyAiErrorMessage(ex, "Yedek hata")
        assertTrue(FirebaseRuntimeHelper.isFirebaseNotInitializedError(ex))
        assertEquals(FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_AI_MESSAGE, msg)
        assertFalse(msg.contains("FirebaseApp.initializeApp"))
    }

    @Test
    fun `maps app check, quota, timeout, and network errors to Turkish`() {
        assertTrue(
            FirebaseRuntimeHelper.friendlyAiErrorMessageFromText("App Check token invalid", "fallback")
                .contains("App Check")
        )
        assertTrue(
            FirebaseRuntimeHelper.friendlyAiErrorMessageFromText("HTTP 429 RESOURCE_EXHAUSTED quota", "fallback")
                .contains("kotası")
        )
        assertTrue(
            FirebaseRuntimeHelper.friendlyAiErrorMessageFromText("Request deadline exceeded timeout", "fallback")
                .contains("zaman aşımına")
        )
        assertTrue(
            FirebaseRuntimeHelper.friendlyAiErrorMessageFromText("Unable to resolve host", "fallback")
                .contains("İnternet bağlantısı")
        )
    }

    @Test(expected = CancellationException::class)
    fun `rethrows CancellationException without swallowing`() {
        FirebaseRuntimeHelper.friendlyAiErrorMessage(CancellationException("cancelled"), "fallback")
    }

    @Test
    fun `maps uninitialized FirebaseApp error to Turkish Auth message`() {
        val ex = IllegalStateException("Default FirebaseApp is not initialized")
        assertEquals(
            FirebaseRuntimeHelper.FIREBASE_NOT_CONFIGURED_CLOUD_MESSAGE,
            FirebaseRuntimeHelper.friendlyAuthErrorMessage(ex, "Auth hata")
        )
    }

    @Test
    fun `normalizes device-reported audio MIME types for Gemini`() {
        assertEquals("audio/mp4", FirebaseRuntimeHelper.normalizeAudioMimeType("audio/x-m4a"))
        assertEquals("audio/mp4", FirebaseRuntimeHelper.normalizeAudioMimeType("audio/mp4a-latm"))
        assertEquals("audio/mpeg", FirebaseRuntimeHelper.normalizeAudioMimeType("audio/mp3"))
        assertEquals("audio/wav", FirebaseRuntimeHelper.normalizeAudioMimeType("audio/x-wav"))
        assertEquals("audio/mpeg", FirebaseRuntimeHelper.normalizeAudioMimeType(null, "kayit.mp3"))
        assertEquals("audio/mp4", FirebaseRuntimeHelper.normalizeAudioMimeType(null, "Toplanti_Kaydi.m4a"))
    }

    @Test
    fun `formats timestamped meeting recording filename cleanly`() {
        assertEquals(
            "Ses Kaydı • 22.12.2026 15:00",
            formatMeetingAudioDisplayName("Toplanti_Kaydi_20261222_150033.m4a")
        )
        assertEquals(
            "Haftalik_Senkron",
            formatMeetingAudioDisplayName("Haftalik_Senkron.mp3")
        )
        assertEquals(
            "Sesli Toplantı Kaydı",
            formatMeetingAudioDisplayName("   ")
        )
    }
}
