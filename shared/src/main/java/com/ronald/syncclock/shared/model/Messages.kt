package com.ronald.syncclock.shared.model

import kotlinx.serialization.Serializable

/** Message payload for alarm dismiss/snooze events. */
@Serializable
data class AlarmEvent(val alarmId: String)

/**
 * All timers on a device. Either device may change timers; the snapshot with
 * the newest [updatedAt] wins.
 */
@Serializable
data class TimerSnapshot(
    val timers: List<ClockTimer> = emptyList(),
    val updatedAt: Long = 0L,
)

/** Phone sleep mode (a Samsung mode) started or ended. */
@Serializable
data class BedtimeState(
    val active: Boolean,
    val changedAt: Long,
)
