package com.ronald.syncclock.phone.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.ServiceCompat
import com.ronald.syncclock.shared.model.Alarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Plays the alarm sound and vibration until dismissed, snoozed, or timed out. */
class AlarmRingService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { stopRinging() }

    private val alarmAudio = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val alarm = intent.getStringExtra(EXTRA_ALARM_ID)?.let(AlarmRepository::get)
                // Publish before the notification so the full-screen activity sees it.
                _ringing.value = alarm
                // Must enter the foreground promptly, even if the alarm vanished.
                startInForeground(alarm)
                if (alarm == null) stopRinging() else startRinging(alarm)
            }
            ACTION_SNOOZE -> {
                _ringing.value?.let { AlarmActions.snooze(it.id) }
                stopRinging()
            }
            else -> stopRinging()
        }
        return START_NOT_STICKY
    }

    private fun startInForeground(alarm: Alarm?) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, AlarmNotifications.ringing(this, alarm), type)
    }

    private fun startRinging(alarm: Alarm) {
        releasePlayback()
        playSound()
        if (alarm.vibrate) vibrate()
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, TIMEOUT_MS)
    }

    private fun playSound() {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAudio)
                setDataSource(this@AlarmRingService, uri)
                isLooping = true
                prepare()
                start()
            }
        }.onFailure { Log.e(TAG, "Could not play alarm sound", it) }.getOrNull()
    }

    private fun vibrate() {
        val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
        @Suppress("DEPRECATION")
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0), alarmAudio)
        vibrator = v
    }

    private fun releasePlayback() {
        player?.runCatching { stop(); release() }
        player = null
        vibrator?.cancel()
        vibrator = null
    }

    private fun stopRinging() {
        handler.removeCallbacks(timeout)
        releasePlayback()
        _ringing.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        releasePlayback()
        _ringing.value = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SyncClock/Alarm"
        private const val ACTION_START = "com.ronald.syncclock.action.RING_START"
        private const val ACTION_SNOOZE = "com.ronald.syncclock.action.RING_SNOOZE"
        private const val ACTION_DISMISS = "com.ronald.syncclock.action.RING_DISMISS"
        private const val EXTRA_ALARM_ID = "alarm_id"
        private const val NOTIFICATION_ID = 1001
        private const val TIMEOUT_MS = 10 * 60_000L

        private val _ringing = MutableStateFlow<Alarm?>(null)

        /** The alarm currently ringing, or null. */
        val ringing: StateFlow<Alarm?> = _ringing.asStateFlow()

        fun startIntent(context: Context, id: String) =
            Intent(context, AlarmRingService::class.java).setAction(ACTION_START).putExtra(EXTRA_ALARM_ID, id)

        fun snoozeIntent(context: Context) =
            Intent(context, AlarmRingService::class.java).setAction(ACTION_SNOOZE)

        fun dismissIntent(context: Context) =
            Intent(context, AlarmRingService::class.java).setAction(ACTION_DISMISS)
    }
}
