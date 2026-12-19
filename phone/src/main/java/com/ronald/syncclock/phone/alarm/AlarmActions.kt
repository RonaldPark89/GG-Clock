package com.ronald.syncclock.phone.alarm

/** State changes that happen when an alarm rings, is snoozed, or is dismissed. */
object AlarmActions {
    const val SNOOZE_MINUTES = 10

    /**
     * Called the moment an alarm fires. Repeating alarms are rescheduled for
     * their next day right away, and one-time alarms are switched off, so the
     * schedule stays correct even if the ringing service is killed.
     */
    fun onFired(id: String) {
        val alarm = AlarmRepository.get(id) ?: return
        AlarmRepository.upsert(
            alarm.copy(snoozedUntil = null, enabled = alarm.repeatDays.isNotEmpty()),
        )
    }

    fun snooze(id: String) {
        val alarm = AlarmRepository.get(id) ?: return
        val until = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
        AlarmRepository.upsert(alarm.copy(enabled = true, snoozedUntil = until))
    }
}
