package com.ronald.syncclock.shared.sync

/** Wearable Data Layer paths shared by the phone and watch apps. */
object SyncPaths {
    // DataItems: replicated state; the latest value survives disconnects.
    const val ALARMS = "/syncclock/alarms"
    const val TIMERS = "/syncclock/timers"

    // Messages: one-shot events, delivered only while connected.
    const val DND_CHANGED = "/syncclock/dnd/changed"
    const val ALARM_DISMISS = "/syncclock/alarm/dismiss"
    const val ALARM_SNOOZE = "/syncclock/alarm/snooze"
    const val TIMER_COMMAND = "/syncclock/timer/command"

    const val KEY_PAYLOAD = "payload"
}
