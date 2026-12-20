package com.ronald.syncclock.shared.ring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.alarm.AlarmRules
import com.ronald.syncclock.shared.core.SyncClockCore
import com.ronald.syncclock.shared.timer.TimerFormat

object RingNotifications {
    private const val CHANNEL_ID = "ringing"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.ringing_channel_name), NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.ringing_channel_description)
            // RingService plays sound and vibration itself.
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun build(context: Context, ringing: Ringing?): Notification {
        val ringScreen = PendingIntent.getActivity(
            context, 0,
            Intent(context, SyncClockCore.ringActivity)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun service(code: Int, intent: Intent) =
            PendingIntent.getService(context, code, intent, PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(ringScreen, true)
            .setContentIntent(ringScreen)

        when (ringing) {
            is Ringing.AlarmRing -> builder
                .setContentTitle(AlarmFormat.time(ringing.alarm.hour, ringing.alarm.minute))
                .setContentText(ringing.alarm.label.ifBlank { context.getString(R.string.alarm) })
                .addAction(0, context.getString(R.string.snooze_minutes, AlarmRules.SNOOZE_MINUTES), service(1, RingService.snoozeIntent(context)))
                .addAction(0, context.getString(R.string.dismiss), service(2, RingService.dismissIntent(context)))
            is Ringing.TimerRing -> builder
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(context.getString(R.string.timer_done))
                .setContentText(ringing.timer.label.ifBlank { TimerFormat.duration(ringing.timer.durationMs) })
                .addAction(0, context.getString(R.string.plus_one_minute), service(3, RingService.addMinuteIntent(context)))
                .addAction(0, context.getString(R.string.dismiss), service(2, RingService.dismissIntent(context)))
            null -> builder.setContentTitle(context.applicationInfo.loadLabel(context.packageManager))
        }
        return builder.build()
    }
}
