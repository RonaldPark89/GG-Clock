package com.ronald.syncclock.shared.alarm

import com.ronald.syncclock.shared.model.Alarm

/** Pure state transitions for alarms, shared by phone and watch. */
object AlarmRules {
    const val SNOOZE_MINUTES = 10

    /** Repeating alarms stay on for their next day; one-time alarms switch off. */
    fun afterFired(alarm: Alarm): Alarm =
        alarm.copy(snoozedUntil = null, enabled = alarm.repeatDays.isNotEmpty())

    fun snoozed(alarm: Alarm, nowMs: Long): Alarm =
        alarm.copy(enabled = true, snoozedUntil = nowMs + SNOOZE_MINUTES * 60_000L)
}
