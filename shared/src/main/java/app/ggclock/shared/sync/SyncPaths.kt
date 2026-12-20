package app.ggclock.shared.sync

/** Wearable Data Layer paths shared by the phone and watch apps. */
object SyncPaths {
    // DataItems: replicated state; the latest value survives disconnects.
    // ALARMS is published by the phone only; TIMERS by both devices.
    const val ALARMS = "/ggclock/alarms"
    const val TIMERS = "/ggclock/timers"

    // Messages: one-shot events, delivered only while connected.
    const val DND_CHANGED = "/ggclock/dnd/changed"
    const val BEDTIME_CHANGED = "/ggclock/bedtime/changed"
    const val ALARM_DISMISS = "/ggclock/alarm/dismiss"
    const val ALARM_SNOOZE = "/ggclock/alarm/snooze"

    // Watch → phone alarm edits; the phone saves them and republishes ALARMS.
    const val ALARM_UPSERT = "/ggclock/alarm/upsert"
    const val ALARM_DELETE = "/ggclock/alarm/delete"

    const val KEY_PAYLOAD = "payload"
}
