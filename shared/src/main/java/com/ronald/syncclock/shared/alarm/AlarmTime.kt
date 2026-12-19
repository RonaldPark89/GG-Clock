package com.ronald.syncclock.shared.alarm

import com.ronald.syncclock.shared.model.Alarm
import java.time.Instant
import java.time.ZonedDateTime

object AlarmTime {
    /**
     * The next time [alarm] should ring after [now], or null if it won't ring.
     * A pending snooze takes precedence over the regular schedule.
     */
    fun nextTrigger(alarm: Alarm, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        if (!alarm.enabled) return null

        val snooze = alarm.snoozedUntil
        if (snooze != null && snooze > now.toInstant().toEpochMilli()) {
            return Instant.ofEpochMilli(snooze).atZone(now.zone)
        }

        var candidate = now.withHour(alarm.hour).withMinute(alarm.minute).withSecond(0).withNano(0)
        if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
        if (alarm.repeatDays.isEmpty()) return candidate

        repeat(7) {
            if (candidate.dayOfWeek.value in alarm.repeatDays) return candidate
            candidate = candidate.plusDays(1)
        }
        return null
    }
}
