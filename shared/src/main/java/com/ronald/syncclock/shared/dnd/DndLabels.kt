package com.ronald.syncclock.shared.dnd

import android.app.NotificationManager
import androidx.annotation.StringRes
import com.ronald.syncclock.shared.R

/** String resource naming an interruption filter value. */
@StringRes
fun dndLabelRes(filter: Int): Int = when (filter) {
    NotificationManager.INTERRUPTION_FILTER_ALL -> R.string.dnd_off
    NotificationManager.INTERRUPTION_FILTER_PRIORITY -> R.string.dnd_priority
    NotificationManager.INTERRUPTION_FILTER_ALARMS -> R.string.dnd_alarms
    NotificationManager.INTERRUPTION_FILTER_NONE -> R.string.dnd_none
    else -> R.string.dnd_unknown
}
