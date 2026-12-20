package com.ronald.syncclock.shared.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/** Loops the default alarm sound and/or a vibration pattern. */
class RingPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private val alarmAudio = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** @param soundUri a bundled sound, or null for the device's alarm sound. */
    fun start(sound: Boolean, vibrate: Boolean, soundUri: android.net.Uri? = null) {
        stop()
        if (sound) playSound(soundUri)
        if (vibrate) vibrate()
    }

    fun stop() {
        player?.let {
            // stop() throws if playback never started; release() is always safe.
            try { it.stop() } catch (_: IllegalStateException) { }
            it.release()
        }
        player = null
        vibrator?.cancel()
        vibrator = null
    }

    private fun playSound(soundUri: android.net.Uri?) {
        val uri = soundUri
            ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: return
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAudio)
                setDataSource(context, uri)
                isLooping = true
                prepare()
                start()
            }
        }.onFailure { Log.e("SyncClock/Ring", "Could not play alarm sound", it) }.getOrNull()
    }

    private fun vibrate() {
        val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        @Suppress("DEPRECATION")
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0), alarmAudio)
        vibrator = v
    }
}
