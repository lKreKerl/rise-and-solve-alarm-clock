package com.example.alarmnew.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

internal class AlarmSignal(private val context: Context) {
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }
    private var player: MediaPlayer? = null
    private var ringing = false
    private var currentRingtone: String? = null

    fun start(ringtoneUri: String?) {
        if (ringing && currentRingtone == ringtoneUri) return
        if (!ringing) startVibration()
        ringing = true
        currentRingtone = ringtoneUri

        stopAudio()
        val sources = listOfNotNull(
            ringtoneUri?.let(Uri::parse),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
        ).distinct()
        play(sources, 0)
    }

    fun stop() {
        if (!ringing) return
        ringing = false
        vibrator?.cancel()
        stopAudio()
    }

    private fun stopAudio() {
        val previous = player
        player = null
        previous?.release()
    }

    private fun play(sources: List<Uri>, index: Int) {
        val source = sources.getOrNull(index) ?: return
        val media = MediaPlayer()
        player = media
        try {
            media.setAudioAttributes(audioAttributes)
            media.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            media.setDataSource(context, source)
            media.isLooping = true
            media.setOnPreparedListener { if (player === it) it.start() }
            media.setOnErrorListener { failed, _, _ ->
                if (player === failed) handlePlaybackFailure(failed, sources, index)
                true
            }
            media.prepareAsync()
        } catch (exception: Exception) {
            Log.w("AlarmSignal", "Could not play the system ringtone", exception)
            handlePlaybackFailure(media, sources, index)
        }
    }

    private fun handlePlaybackFailure(media: MediaPlayer, sources: List<Uri>, index: Int) {
        player = null
        media.release()
        play(sources, index + 1)
    }

    @Suppress("DEPRECATION")
    private fun startVibration() {
        val deviceVibrator = vibrator ?: return
        if (!deviceVibrator.hasVibrator()) return
        val rhythm = longArrayOf(0, 600, 400, 600, 800)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            deviceVibrator.vibrate(
                VibrationEffect.createWaveform(rhythm, 0),
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            deviceVibrator.vibrate(VibrationEffect.createWaveform(rhythm, 0), audioAttributes)
        } else {
            deviceVibrator.vibrate(rhythm, 0, audioAttributes)
        }
    }
}
