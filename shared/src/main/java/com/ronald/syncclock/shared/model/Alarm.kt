package com.ronald.syncclock.shared.model

import kotlinx.serialization.Serializable

/**
 * An alarm owned by the phone app. The watch keeps a copy so it can ring
 * even when the phone is out of range.
 *
 * @property repeatDays ISO day-of-week numbers (1 = Monday .. 7 = Sunday).
 *                      Empty means a one-time alarm.
 */
@Serializable
data class Alarm(
    val id: String,
    val hour: Int,
    val minute: Int,
    val repeatDays: Set<Int> = emptySet(),
    val label: String = "",
    val enabled: Boolean = true,
    val vibrate: Boolean = true,
    /** Epoch millis of a pending snooze, or null when not snoozed. */
    val snoozedUntil: Long? = null,
    /** An AlarmSounds id; "system" is the device's own alarm sound. */
    val sound: String = "system",
)
