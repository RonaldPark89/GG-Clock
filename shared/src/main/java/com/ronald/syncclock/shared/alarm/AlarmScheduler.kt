package com.ronald.syncclock.shared.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ronald.syncclock.shared.core.SyncClockCore
import com.ronald.syncclock.shared.core.SyncClockReceiver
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

    /** Cancels alarms that disappeared and (re)schedules the rest. */
    fun reconcile(context: Context, old: List<Alarm>, new: List<Alarm>) {
        val ids = new.map { it.id }.toSet()
        old.filter { it.id !in ids }.forEach { cancel(context, it.id) }
        scheduleAll(context, new)
    }

    fun schedule(context: Context, alarm: Alarm) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val fire = SyncClockReceiver.alarmFirePendingIntent(context, alarm.id)
        val trigger = AlarmTime.nextTrigger(alarm)
        if (trigger == null) {
            alarmManager.cancel(fire)
            return
        }
        val show = PendingIntent.getActivity(
            context, 0, Intent(context, SyncClockCore.mainActivity), PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(trigger.toInstant().toEpochMilli(), show), fire)
            Log.i(TAG, "Scheduled ${alarm.id} at $trigger")
        } catch (e: SecurityException) {
            Log.e(TAG, "Exact alarm permission missing", e)
        }
    }

    fun cancel(context: Context, id: String) {
        context.getSystemService(AlarmManager::class.java)
            .cancel(SyncClockReceiver.alarmFirePendingIntent(context, id))
    }
}
