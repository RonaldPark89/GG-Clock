package com.ronald.syncclock.shared.timer

import com.ronald.syncclock.shared.model.ClockTimer
import com.ronald.syncclock.shared.model.TimerStatus

/** Pure state transitions for timers. */
object TimerMath {
    private const val MINUTE = 60_000L

    fun start(id: String, durationMs: Long, label: String, now: Long) = ClockTimer(
        id = id,
        durationMs = durationMs,
        status = TimerStatus.RUNNING,
        endsAt = now + durationMs,
        remainingMs = durationMs,
        label = label,
    )

    fun remaining(timer: ClockTimer, now: Long): Long = when (timer.status) {
        TimerStatus.RUNNING -> maxOf(0L, (timer.endsAt ?: now) - now)
        TimerStatus.PAUSED -> timer.remainingMs
        TimerStatus.RINGING -> 0L
    }

    fun pause(timer: ClockTimer, now: Long): ClockTimer =
        if (timer.status != TimerStatus.RUNNING) timer
        else timer.copy(status = TimerStatus.PAUSED, remainingMs = remaining(timer, now), endsAt = null)

    fun resume(timer: ClockTimer, now: Long): ClockTimer =
        if (timer.status != TimerStatus.PAUSED) timer
        else timer.copy(status = TimerStatus.RUNNING, endsAt = now + timer.remainingMs)

    fun addMinute(timer: ClockTimer, now: Long): ClockTimer = when (timer.status) {
        TimerStatus.RUNNING -> timer.copy(
            endsAt = (timer.endsAt ?: now) + MINUTE,
            durationMs = timer.durationMs + MINUTE,
        )
        TimerStatus.PAUSED -> timer.copy(
            remainingMs = timer.remainingMs + MINUTE,
            durationMs = timer.durationMs + MINUTE,
        )
        TimerStatus.RINGING -> timer.copy(
            status = TimerStatus.RUNNING,
            endsAt = now + MINUTE,
            remainingMs = MINUTE,
        )
    }

    fun ringing(timer: ClockTimer): ClockTimer =
        timer.copy(status = TimerStatus.RINGING, remainingMs = 0L)
}
