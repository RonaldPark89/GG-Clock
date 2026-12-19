package com.ronald.syncclock.shared.sync

/** Wearable Data Layer paths shared by the phone and watch apps. */
object SyncPaths {
    // DataItems: replicated state; the latest value survives disconnects.
    // ALARMS is published by the phone only; TIMERS by both devices.
    const val ALARMS = "/syncclock/alarms"
    const val TIMERS = "/syncclock/timers"

    // Messages: one-shot events, delivered only while connected.
    const val DND_CHANGED = "/syncclock/dnd/changed"
    const val BEDTIME_CHANGED = "/syncclock/bedtime/changed"
    const val ALARM_DISMISS = "/syncclock/alarm/dismiss"
    const val ALARM_SNOOZE = "/syncclock/alarm/snooze"

    // Watch → phone alarm edits; the phone saves them and republishes ALARMS.
    const val ALARM_UPSERT = "/syncclock/alarm/upsert"
    const val ALARM_DELETE = "/syncclock/alarm/delete"

    const val KEY_PAYLOAD = "payload"
}
