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

    @Test fun formattingKorean() {
        assertEquals("오전 12:00", AlarmFormat.time(0, 0, ko = true))
        assertEquals("오전 7:05", AlarmFormat.time(7, 5, ko = true))
        assertEquals("오후 12:30", AlarmFormat.time(12, 30, ko = true))
        assertEquals("오후 11:59", AlarmFormat.time(23, 59, ko = true))
        assertEquals("평일", AlarmFormat.repeat(setOf(1, 2, 3, 4, 5), ko = true))
        assertEquals("주말", AlarmFormat.repeat(setOf(6, 7), ko = true))
        assertEquals("매일", AlarmFormat.repeat((1..7).toSet(), ko = true))
        assertEquals("월, 수, 금", AlarmFormat.repeat(setOf(5, 1, 3), ko = true))
        assertEquals("월–토", AlarmFormat.repeat((1..6).toSet(), ko = true))
        assertEquals("한 번", AlarmFormat.repeat(emptySet(), ko = true))
        assertEquals("일요일", AlarmFormat.dayNameLong(7, ko = true))
        assertEquals("8시간 30분 후에 울립니다", AlarmFormat.untilRing(0, (8 * 60 + 30) * 60_000L, ko = true))
        assertEquals("1일 1분 후에 울립니다", AlarmFormat.untilRing(0, (24 * 60 + 1) * 60_000L, ko = true))
        assertEquals("1분 이내에 울립니다", AlarmFormat.untilRing(0, 0, ko = true))
    }

    @Test fun formattingEnglish() {
        assertEquals("12:00 AM", AlarmFormat.time(0, 0, ko = false))
        assertEquals("7:05 AM", AlarmFormat.time(7, 5, ko = false))
        assertEquals("12:30 PM", AlarmFormat.time(12, 30, ko = false))
        assertEquals("11:59 PM", AlarmFormat.time(23, 59, ko = false))
        assertEquals("Weekdays", AlarmFormat.repeat(setOf(1, 2, 3, 4, 5), ko = false))
        assertEquals("Weekends", AlarmFormat.repeat(setOf(6, 7), ko = false))
        assertEquals("Every day", AlarmFormat.repeat((1..7).toSet(), ko = false))
        assertEquals("Mon, Wed, Fri", AlarmFormat.repeat(setOf(5, 1, 3), ko = false))
        assertEquals("Mon–Sat", AlarmFormat.repeat((1..6).toSet(), ko = false))
        assertEquals("Mon, Wed–Fri", AlarmFormat.repeat(setOf(1, 3, 4, 5), ko = false))
        assertEquals("Tue, Wed, Sat", AlarmFormat.repeat(setOf(2, 3, 6), ko = false))
        assertEquals("Once", AlarmFormat.repeat(emptySet(), ko = false))
        assertEquals("Sunday", AlarmFormat.dayNameLong(7, ko = false))
        assertEquals("Rings in 8 hr 30 min", AlarmFormat.untilRing(0, (8 * 60 + 30) * 60_000L, ko = false))
        assertEquals("Rings in 1 d 1 min", AlarmFormat.untilRing(0, (24 * 60 + 1) * 60_000L, ko = false))
        assertEquals("Rings in under a minute", AlarmFormat.untilRing(0, 0, ko = false))
    }

    @Test fun languageFollowsLocale() {
        assertEquals(true, com.ronald.syncclock.shared.core.Lang.isKorean(java.util.Locale.KOREA))
        assertEquals(false, com.ronald.syncclock.shared.core.Lang.isKorean(java.util.Locale.US))
        assertEquals(false, com.ronald.syncclock.shared.core.Lang.isKorean(java.util.Locale.JAPAN))
    }
}
