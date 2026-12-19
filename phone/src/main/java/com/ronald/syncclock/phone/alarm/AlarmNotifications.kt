package com.ronald.syncclock.phone.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ronald.syncclock.phone.R
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.model.Alarm

object AlarmNotifications {
    private const val CHANNEL_ID = "alarm_ringing"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "울리는 알람", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "알람이 울릴 때 표시됩니다"
            // The service plays sound and vibration itself.
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun ringing(context: Context, alarm: Alarm?): Notification {
        val ringScreen = PendingIntent.getActivity(
            context, 0,
            Intent(context, AlarmRingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val snooze = PendingIntent.getService(
            context, 1, AlarmRingService.snoozeIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getService(
            context, 2, AlarmRingService.dismissIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        val title = alarm?.let { AlarmFormat.time(it.hour, it.minute) } ?: "알람"
        val text = alarm?.label?.ifBlank { null } ?: "알람"

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(ringScreen, true)
            .setContentIntent(ringScreen)
            .addAction(0, "스누즈 ${AlarmActions.SNOOZE_MINUTES}분", snooze)
            .addAction(0, "해제", dismiss)
            .build()
    }
}
