package com.ronald.syncclock.shared.dnd

import android.app.NotificationManager

/** Human-readable (Korean) name for an interruption filter value. */
fun dndLabel(filter: Int): String = when (filter) {
    NotificationManager.INTERRUPTION_FILTER_ALL -> "꺼짐"
    NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "켜짐 (중요 알림만)"
    NotificationManager.INTERRUPTION_FILTER_ALARMS -> "켜짐 (알람만)"
    NotificationManager.INTERRUPTION_FILTER_NONE -> "켜짐 (모두 차단)"
    else -> "알 수 없음"
}
