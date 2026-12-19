package com.ronald.syncclock.shared.alarm

import com.ronald.syncclock.shared.model.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeTest {
    private val zone = ZoneId.of("Asia/Seoul")

    // Friday 2026-12-18 08:00
    private val fridayMorning = ZonedDateTime.of(2026, 12, 18, 8, 0, 0, 0, zone)

    private fun alarm(hour: Int, minute: Int, days: Set<Int> = emptySet()) =
        Alarm(id = "a", hour = hour, minute = minute, repeatDays = days)

    @Test fun oneTimeLaterToday() {
        val next = AlarmTime.nextTrigger(alarm(9, 30), fridayMorning)
        assertEquals(ZonedDateTime.of(2026, 12, 18, 9, 30, 0, 0, zone), next)
    }

    @Test fun oneTimeAlreadyPassedRollsToTomorrow() {
        val next = AlarmTime.nextTrigger(alarm(7, 0), fridayMorning)
        assertEquals(ZonedDateTime.of(2026, 12, 19, 7, 0, 0, 0, zone), next)
    }

    @Test fun sameMinuteAsNowRollsToTomorrow() {
        val next = AlarmTime.nextTrigger(alarm(8, 0), fridayMorning)
        assertEquals(19, next!!.dayOfMonth)
    }

    @Test fun weekdaysAfterFridayAlarmSkipsToMonday() {
        val next = AlarmTime.nextTrigger(alarm(7, 0, setOf(1, 2, 3, 4, 5)), fridayMorning)
        assertEquals(DayOfWeek.MONDAY, next!!.dayOfWeek)
        assertEquals(21, next.dayOfMonth)
    }

    @Test fun repeatingLaterTodayRingsToday() {
        val next = AlarmTime.nextTrigger(alarm(21, 0, setOf(5)), fridayMorning)
        assertEquals(18, next!!.dayOfMonth)
    }

    @Test fun pendingSnoozeWins() {
        val snoozeAt = fridayMorning.plusMinutes(10).toInstant().toEpochMilli()
        val next = AlarmTime.nextTrigger(alarm(7, 0).copy(snoozedUntil = snoozeAt), fridayMorning)
        assertEquals(snoozeAt, next!!.toInstant().toEpochMilli())
    }

    @Test fun expiredSnoozeIsIgnored() {
        val past = fridayMorning.minusMinutes(1).toInstant().toEpochMilli()
        val next = AlarmTime.nextTrigger(alarm(9, 0).copy(snoozedUntil = past), fridayMorning)
        assertEquals(9, next!!.hour)
    }

    @Test fun disabledNeverRings() {
        assertNull(AlarmTime.nextTrigger(alarm(9, 0).copy(enabled = false), fridayMorning))
    }

    @Test fun formatting() {
        assertEquals("오전 12:00", AlarmFormat.time(0, 0))
        assertEquals("오전 7:05", AlarmFormat.time(7, 5))
        assertEquals("오후 12:30", AlarmFormat.time(12, 30))
        assertEquals("오후 11:59", AlarmFormat.time(23, 59))
        assertEquals("평일", AlarmFormat.repeat(setOf(1, 2, 3, 4, 5)))
        assertEquals("주말", AlarmFormat.repeat(setOf(6, 7)))
        assertEquals("매일", AlarmFormat.repeat((1..7).toSet()))
        assertEquals("월, 수, 금", AlarmFormat.repeat(setOf(5, 1, 3)))
        assertEquals("한 번", AlarmFormat.repeat(emptySet()))
        assertEquals("8시간 30분 후에 울립니다", AlarmFormat.untilRing(0, (8 * 60 + 30) * 60_000L))
        assertEquals("1일 1분 후에 울립니다", AlarmFormat.untilRing(0, (24 * 60 + 1) * 60_000L))
    }
}
