package com.ronald.syncclock.phone.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.ronald.syncclock.phone.MainActivity
import com.ronald.syncclock.shared.alarm.AlarmTime
import com.ronald.syncclock.shared.model.Alarm

/**
 * Schedules alarms with AlarmManager.setAlarmClock(): exact, allowed in Doze,
 * and shown as the next alarm in the status bar.
 */
object AlarmScheduler {
    private const val TAG = "SyncClock/Alarm"

    fun scheduleAll(context: Context, alarms: List<Alarm>) {
        alarms.forEach { schedule(context, it) }
    }

    fun schedule(context: Context, alarm: Alarm) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val fire = firePendingIntent(context, alarm.id)
        val trigger = AlarmTime.nextTrigger(alarm)
        if (trigger == null) {
            alarmManager.cancel(fire)
            return
        }
        val info = AlarmManager.AlarmClockInfo(trigger.toInstant().toEpochMilli(), showPendingIntent(context))
        try {
            alarmManager.setAlarmClock(info, fire)
            Log.i(TAG, "Scheduled ${alarm.id} at $trigger")
        } catch (e: SecurityException) {
            Log.e(TAG, "Exact alarm permission missing", e)
        }
    }

    fun cancel(context: Context, id: String) {
        context.getSystemService(AlarmManager::class.java).cancel(firePendingIntent(context, id))
    }

    private fun firePendingIntent(context: Context, id: String): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_FIRE)
            // Unique data per alarm so each gets its own PendingIntent.
            .setData(Uri.parse("syncclock://alarm/$id"))
            .putExtra(AlarmReceiver.EXTRA_ALARM_ID, id)
        return PendingIntent.getBroadcast(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun showPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
}
