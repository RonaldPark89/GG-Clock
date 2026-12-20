package app.ggclock.shared.core

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.core.content.ContextCompat
import app.ggclock.shared.alarm.AlarmScheduler
import app.ggclock.shared.model.TimerStatus
import app.ggclock.shared.ring.RingService
import app.ggclock.shared.timer.TimerStore

/** Fires alarms and timers; reschedules after reboot, clock changes, and updates. */
class GGClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ALARM_FIRE -> {
                val id = intent.getStringExtra(EXTRA_ID) ?: return
                ContextCompat.startForegroundService(context, RingService.ringAlarmIntent(context, id))
                GGClockCore.alarms.onFired(id)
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
                AlarmScheduler.scheduleAll(context, GGClockCore.alarms.all())
                TimerStore.rescheduleAll()
            }
        }
    }

    companion object {
        private const val ACTION_ALARM_FIRE = "app.ggclock.action.ALARM_FIRE"
        private const val ACTION_TIMER_FIRE = "app.ggclock.action.TIMER_FIRE"
        private const val EXTRA_ID = "id"

        fun alarmFirePendingIntent(context: Context, id: String) =
            firePendingIntent(context, ACTION_ALARM_FIRE, "alarm", id)

        fun timerFirePendingIntent(context: Context, id: String) =
            firePendingIntent(context, ACTION_TIMER_FIRE, "timer", id)

        private fun firePendingIntent(context: Context, action: String, kind: String, id: String): PendingIntent {
            val intent = Intent(context, GGClockReceiver::class.java)
                .setAction(action)
                // Unique data per item so each gets its own PendingIntent.
                .setData("ggclock://$kind/$id".toUri())
                .putExtra(EXTRA_ID, id)
            return PendingIntent.getBroadcast(
                context, "$kind/$id".hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}
