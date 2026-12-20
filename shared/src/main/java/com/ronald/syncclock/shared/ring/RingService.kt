package com.ronald.syncclock.shared.ring

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.ronald.syncclock.shared.alarm.AlarmSounds
import com.ronald.syncclock.shared.core.SyncClockCore
import com.ronald.syncclock.shared.model.AlarmEvent
import com.ronald.syncclock.shared.sync.DataLayer
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths
import com.ronald.syncclock.shared.timer.TimerStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Rings an alarm or timer until it is dismissed, snoozed, or times out, here
 * or on the other device.
 *
 * - Alarm dismiss/snooze here → message to the other device, which stops too.
 * - Timer dismiss here → timer removed → snapshot sync → other device stops.
 */
class RingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { stopRinging() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: RingPlayer

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        player = RingPlayer(this)
        // A ringing timer removed on the other device stops ringing here.
        scope.launch {
            TimerStore.snapshot.collect { snapshot ->
                val ringing = RingState.current.value
                if (ringing is Ringing.TimerRing && snapshot.timers.none { it.id == ringing.timer.id }) {
                    stopRinging()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getStringExtra(EXTRA_ID)
        when (intent?.action) {
            ACTION_RING_ALARM -> ring(id?.let { SyncClockCore.alarms.get(it) }?.let { Ringing.AlarmRing(it) })
            ACTION_RING_TIMER -> ring(id?.let { TimerStore.find(it) }?.let { Ringing.TimerRing(it) })
            ACTION_SNOOZE -> {
                (RingState.current.value as? Ringing.AlarmRing)?.let {
                    SyncClockCore.alarms.snooze(it.alarm.id)
                    sendAlarmEvent(SyncPaths.ALARM_SNOOZE, it.alarm.id)
                }
                stopRinging()
            }
            ACTION_ADD_MINUTE -> {
                (RingState.current.value as? Ringing.TimerRing)?.let { TimerStore.addMinute(it.timer.id) }
                stopRinging()
            }
            ACTION_DISMISS -> {
                when (val ringing = RingState.current.value) {
                    is Ringing.AlarmRing -> sendAlarmEvent(SyncPaths.ALARM_DISMISS, ringing.alarm.id)
                    is Ringing.TimerRing -> TimerStore.remove(ringing.timer.id)
                    null -> Unit
                }
                stopRinging()
            }
            else -> stopRinging()
        }
        return START_NOT_STICKY
    }

    private fun ring(ringing: Ringing?) {
        // Publish before the notification so the full-screen activity sees it.
        RingState.set(ringing)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else 0
        // Must enter the foreground promptly, even if the alarm/timer vanished.
        ServiceCompat.startForeground(this, NOTIFICATION_ID, RingNotifications.build(this, ringing), type)
        if (ringing == null) {
            stopRinging()
            return
        }
        val alarm = (ringing as? Ringing.AlarmRing)?.alarm
        player.start(
            sound = SyncClockCore.playSound,
            vibrate = alarm?.vibrate ?: true,
            soundUri = alarm?.let { AlarmSounds.uri(this, it.sound) },
        )
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, TIMEOUT_MS)
    }

    private fun sendAlarmEvent(path: String, alarmId: String) {
        DataLayer.sendToAllAsync(this, path, SyncCodec.encode(AlarmEvent(alarmId)))
    }

    private fun stopIfRingingAlarm(alarmId: String) {
        if ((RingState.current.value as? Ringing.AlarmRing)?.alarm?.id == alarmId) stopRinging()
    }

    private fun stopRinging() {
        handler.removeCallbacks(timeout)
        player.stop()
        RingState.set(null)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        scope.cancel()
        player.stop()
        RingState.set(null)
        instance = null
        super.onDestroy()
    }

    companion object {
        private const val ACTION_RING_ALARM = "com.ronald.syncclock.action.RING_ALARM"
        private const val ACTION_RING_TIMER = "com.ronald.syncclock.action.RING_TIMER"
        private const val ACTION_SNOOZE = "com.ronald.syncclock.action.RING_SNOOZE"
        private const val ACTION_ADD_MINUTE = "com.ronald.syncclock.action.RING_ADD_MINUTE"
        private const val ACTION_DISMISS = "com.ronald.syncclock.action.RING_DISMISS"
        private const val EXTRA_ID = "id"
        private const val NOTIFICATION_ID = 1001
        private const val TIMEOUT_MS = 10 * 60_000L

        @Volatile
        private var instance: RingService? = null

        /** The other device dismissed or snoozed this alarm. */
        fun stopForRemote(alarmId: String) {
            val service = instance ?: return
            service.handler.post { service.stopIfRingingAlarm(alarmId) }
        }

        fun ringAlarmIntent(context: Context, id: String) = intent(context, ACTION_RING_ALARM).putExtra(EXTRA_ID, id)
        fun ringTimerIntent(context: Context, id: String) = intent(context, ACTION_RING_TIMER).putExtra(EXTRA_ID, id)
        fun snoozeIntent(context: Context) = intent(context, ACTION_SNOOZE)
        fun addMinuteIntent(context: Context) = intent(context, ACTION_ADD_MINUTE)
        fun dismissIntent(context: Context) = intent(context, ACTION_DISMISS)

        private fun intent(context: Context, action: String) =
            Intent(context, RingService::class.java).setAction(action)
    }
}
