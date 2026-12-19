package com.ronald.syncclock.shared.timer

import com.ronald.syncclock.shared.alarm.AlarmRules
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.TimerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerMathTest {
    private val t0 = 1_000_000L
    private val fiveMin = 5 * 60_000L
    private val running = TimerMath.start("t", fiveMin, "", t0)

    @Test fun startRunsUntilDuration() {
        assertEquals(TimerStatus.RUNNING, running.status)
        assertEquals(t0 + fiveMin, running.endsAt)
        assertEquals(fiveMin - 10_000, TimerMath.remaining(running, t0 + 10_000))
        assertEquals(0L, TimerMath.remaining(running, t0 + fiveMin + 5_000))
    }

    @Test fun pauseFreezesRemaining() {
        val paused = TimerMath.pause(running, t0 + 60_000)
        assertEquals(TimerStatus.PAUSED, paused.status)
        assertNull(paused.endsAt)
        assertEquals(4 * 60_000L, TimerMath.remaining(paused, t0 + 999_999))
    }

    @Test fun resumeContinuesFromPausedRemaining() {
        val paused = TimerMath.pause(running, t0 + 60_000)
        val resumed = TimerMath.resume(paused, t0 + 600_000)
        assertEquals(TimerStatus.RUNNING, resumed.status)
        assertEquals(t0 + 600_000 + 4 * 60_000L, resumed.endsAt)
    }

    @Test fun pauseAndResumeAreNoOpsInWrongState() {
        assertEquals(running, TimerMath.resume(running, t0))
        val paused = TimerMath.pause(running, t0)
        assertEquals(paused, TimerMath.pause(paused, t0 + 1))
    }

    @Test fun addMinuteWhileRunningExtendsEnd() {
        val longer = TimerMath.addMinute(running, t0)
        assertEquals(t0 + fiveMin + 60_000, longer.endsAt)
        assertEquals(fiveMin + 60_000, longer.durationMs)
    }

    @Test fun addMinuteWhileRingingRestartsForOneMinute() {
        val ringing = TimerMath.ringing(running)
        val again = TimerMath.addMinute(ringing, t0 + fiveMin + 3_000)
        assertEquals(TimerStatus.RUNNING, again.status)
        assertEquals(t0 + fiveMin + 3_000 + 60_000, again.endsAt)
    }

    @Test fun ringingHasNothingLeft() {
        assertEquals(0L, TimerMath.remaining(TimerMath.ringing(running), t0))
    }

    @Test fun formatting() {
        assertEquals("0:00", TimerFormat.clock(0))
        assertEquals("0:01", TimerFormat.clock(1))
        assertEquals("1:05", TimerFormat.clock(65_000))
        assertEquals("1:02:05", TimerFormat.clock(3_725_000))
        assertEquals("5분", TimerFormat.duration(fiveMin, ko = true))
        assertEquals("1시간 30분", TimerFormat.duration(90 * 60_000L, ko = true))
        assertEquals("1분 30초", TimerFormat.duration(90_000, ko = true))
        assertEquals("45초", TimerFormat.duration(45_000, ko = true))
        assertEquals("5 min", TimerFormat.duration(fiveMin, ko = false))
        assertEquals("1 hr 30 min", TimerFormat.duration(90 * 60_000L, ko = false))
        assertEquals("1 min 30 sec", TimerFormat.duration(90_000, ko = false))
        assertEquals("45 sec", TimerFormat.duration(45_000, ko = false))
    }

    @Test fun alarmRules() {
        val once = Alarm(id = "a", hour = 7, minute = 0)
        val weekly = once.copy(repeatDays = setOf(1))
        assertFalse(AlarmRules.afterFired(once).enabled)
        assertTrue(AlarmRules.afterFired(weekly).enabled)
        assertNull(AlarmRules.afterFired(weekly.copy(snoozedUntil = 5)).snoozedUntil)

        val snoozed = AlarmRules.snoozed(once.copy(enabled = false), t0)
        assertTrue(snoozed.enabled)
        assertEquals(t0 + AlarmRules.SNOOZE_MINUTES * 60_000L, snoozed.snoozedUntil)
    }
}
