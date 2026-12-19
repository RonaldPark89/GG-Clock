package com.ronald.syncclock.shared.ring

import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.ClockTimer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What is ringing right now. */
sealed interface Ringing {
    data class AlarmRing(val alarm: Alarm) : Ringing
    data class TimerRing(val timer: ClockTimer) : Ringing
}

object RingState {
    private val _current = MutableStateFlow<Ringing?>(null)

    /** The alarm or timer currently ringing on this device, or null. */
    val current: StateFlow<Ringing?> = _current.asStateFlow()

    internal fun set(ringing: Ringing?) {
        _current.value = ringing
    }
}
