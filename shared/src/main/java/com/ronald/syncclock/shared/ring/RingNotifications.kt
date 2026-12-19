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
        val channel = NotificationChannel(CHANNEL_ID, "울리는 알람과 타이머", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "알람이나 타이머가 울릴 때 표시됩니다"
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
                .setContentText(ringing.alarm.label.ifBlank { "알람" })
                .addAction(0, "스누즈 ${AlarmRules.SNOOZE_MINUTES}분", service(1, RingService.snoozeIntent(context)))
                .addAction(0, "해제", service(2, RingService.dismissIntent(context)))
            is Ringing.TimerRing -> builder
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle("타이머 종료")
                .setContentText(ringing.timer.label.ifBlank { TimerFormat.duration(ringing.timer.durationMs) })
                .addAction(0, "+1분", service(3, RingService.addMinuteIntent(context)))
                .addAction(0, "해제", service(2, RingService.dismissIntent(context)))
            null -> builder.setContentTitle("SyncClock")
        }
        return builder.build()
    }
}
