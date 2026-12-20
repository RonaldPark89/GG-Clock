package com.ronald.syncclock.shared.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import com.ronald.syncclock.shared.alarm.AlarmSounds

/** Plays an alarm sound once, at alarm volume, so it can be heard before choosing it. */
class SoundPreview(private val context: Context) {
    private var player: MediaPlayer? = null

    fun play(soundId: String) {
        stop()
        val uri = AlarmSounds.uri(context, soundId)
            ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: return
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(context, uri)
                prepare()
                start()
            }
        }.getOrNull()
    }

    fun stop() {
        player?.let {
            // stop() throws if playback never started; release() is always safe.
            try { it.stop() } catch (_: IllegalStateException) { }
            it.release()
        }
        player = null
    }
}
