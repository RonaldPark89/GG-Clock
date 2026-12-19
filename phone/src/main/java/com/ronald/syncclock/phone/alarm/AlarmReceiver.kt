package com.ronald.syncclock.phone.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Starts ringing when an alarm fires; reschedules after reboot or clock changes. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE -> {
                val id = intent.getStringExtra(EXTRA_ALARM_ID) ?: return
                ContextCompat.startForegroundService(context, AlarmRingService.startIntent(context, id))
                AlarmActions.onFired(id)
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> AlarmScheduler.scheduleAll(context, AlarmRepository.alarms.value)
        }
    }

    companion object {
        const val ACTION_FIRE = "com.ronald.syncclock.action.ALARM_FIRE"
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}
