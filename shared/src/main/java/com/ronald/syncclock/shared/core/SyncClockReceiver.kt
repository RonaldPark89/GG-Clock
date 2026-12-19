package com.ronald.syncclock.shared.core

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.core.content.ContextCompat
import com.ronald.syncclock.shared.alarm.AlarmScheduler
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.ring.RingService
import com.ronald.syncclock.shared.timer.TimerStore

/** Fires alarms and timers; reschedules after reboot, clock changes, and updates. */
class SyncClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ALARM_FIRE -> {
                val id = intent.getStringExtra(EXTRA_ID) ?: return
                ContextCompat.startForegroundService(context, RingService.ringAlarmIntent(context, id))
                SyncClockCore.alarms.onFired(id)
            }
            ACTION_TIMER_FIRE -> {
                val id = intent.getStringExtra(EXTRA_ID) ?: return
                // Gone means it was dismissed on the other device first.
                val timer = TimerStore.find(id) ?: return
                if (timer.status == TimerStatus.PAUSED) return
                TimerStore.markRinging(id)
                ContextCompat.startForegroundService(context, RingService.ringTimerIntent(context, id))
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                AlarmScheduler.scheduleAll(context, SyncClockCore.alarms.all())
                TimerStore.rescheduleAll()
            }
        }
    }

    companion object {
        private const val ACTION_ALARM_FIRE = "com.ronald.syncclock.action.ALARM_FIRE"
        private const val ACTION_TIMER_FIRE = "com.ronald.syncclock.action.TIMER_FIRE"
        private const val EXTRA_ID = "id"

        fun alarmFirePendingIntent(context: Context, id: String) =
            firePendingIntent(context, ACTION_ALARM_FIRE, "alarm", id)

        fun timerFirePendingIntent(context: Context, id: String) =
            firePendingIntent(context, ACTION_TIMER_FIRE, "timer", id)

        private fun firePendingIntent(context: Context, action: String, kind: String, id: String): PendingIntent {
            val intent = Intent(context, SyncClockReceiver::class.java)
                .setAction(action)
                // Unique data per item so each gets its own PendingIntent.
                .setData("syncclock://$kind/$id".toUri())
                .putExtra(EXTRA_ID, id)
            return PendingIntent.getBroadcast(
                context, "$kind/$id".hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}
