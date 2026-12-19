package com.ronald.syncclock.shared.model

import kotlinx.serialization.Serializable

/**
 * Do Not Disturb state exchanged between devices.
 *
 * @property filter An android.app.NotificationManager.INTERRUPTION_FILTER_* value.
 * @property changedAt Epoch millis of the change; used to ignore stale echoes.
 */
@Serializable
data class DndState(
    val filter: Int,
    val changedAt: Long,
)
