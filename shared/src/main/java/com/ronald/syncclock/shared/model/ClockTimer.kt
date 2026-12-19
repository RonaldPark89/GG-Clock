package com.ronald.syncclock.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class TimerStatus { RUNNING, PAUSED, RINGING }

/**
 * A countdown timer. While RUNNING, [endsAt] is authoritative; while PAUSED,
 * [remainingMs] is. Using an absolute end time keeps both devices in step
 * without streaming ticks.
 */
@Serializable
data class ClockTimer(
    val id: String,
    val durationMs: Long,
    val status: TimerStatus,
    val endsAt: Long? = null,
    val remainingMs: Long = durationMs,
    val label: String = "",
)
