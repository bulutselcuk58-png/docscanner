package com.example.scanner

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import com.example.core.CrashGuard
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight mono AAC (.m4a) voice recorder tailored for meeting minutes
 * so long recordings remain compact enough (< 18 MB) for multimodal AI analysis.
 */
class MeetingAudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    var isRecording: Boolean = false
        private set

    fun getAudioDir(): File {
        val dir = File(context.filesDir, "meeting_audio")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun startRecording(): File? {
        stopAndDiscardIfActive()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val target = File(getAudioDir(), "Toplanti_Kaydi_$stamp.m4a")
        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16_000)
            mr.setAudioChannels(1)
            mr.setAudioEncodingBitRate(48_000)
            mr.setOutputFile(target.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            outputFile = target
            isRecording = true
            target
        } catch (e: Exception) {
            Log.e("MeetingAudioRecorder", "Failed to start recording", e)
            CrashGuard.recordException(context, "Toplantı Ses Kaydı Başlatma", e)
            runCatching { target.delete() }
            recorder = null
            outputFile = null
            isRecording = false
            null
        }
    }

    fun stopRecording(): File? {
        val mr = recorder ?: return null
        val file = outputFile
        return try {
            mr.stop()
            mr.release()
            recorder = null
            isRecording = false
            outputFile = null
            if (file != null && file.exists() && file.length() > 0L) file else null
        } catch (e: Exception) {
            Log.e("MeetingAudioRecorder", "Failed to stop recording cleanly", e)
            CrashGuard.recordException(context, "Toplantı Ses Kaydı Durdurma", e)
            runCatching { mr.release() }
            runCatching { file?.delete() }
            recorder = null
            outputFile = null
            isRecording = false
            null
        }
    }

    fun stopAndDiscardIfActive() {
        val mr = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        isRecording = false
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
    }
}
