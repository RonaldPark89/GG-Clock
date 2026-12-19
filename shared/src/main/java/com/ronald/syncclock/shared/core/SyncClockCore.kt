package com.ronald.syncclock.shared.core

import android.app.Activity
import android.content.Context
import android.util.Log
import com.ronald.syncclock.shared.alarm.AlarmScheduler
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.TimerSnapshot
import com.ronald.syncclock.shared.ring.RingNotifications
import com.ronald.syncclock.shared.sync.DataLayer
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths
import com.ronald.syncclock.shared.timer.TimerStore

/**
 * Where alarms live on this device. The phone owns the list; the watch keeps
 * a replica it can still ring from while disconnected.
 */
interface AlarmSource {
    fun get(id: String): Alarm?
    fun all(): List<Alarm>

    /** The alarm just fired. */
    fun onFired(id: String)

    /** Snoozed here or on the other device. */
    fun snooze(id: String)

    /** The phone published a new alarm list (only the watch acts on this). */
    fun onRemoteAlarms(alarms: List<Alarm>) {}

    /** The watch added or edited an alarm (only the phone acts on this). */
    fun upsertFromRemote(alarm: Alarm) {}

    /** The watch deleted an alarm (only the phone acts on this). */
    fun deleteFromRemote(id: String) {}
}

/** Per-app wiring for the shared alarm/timer engine. Call [init] from Application.onCreate. */
object SyncClockCore {
    private const val TAG = "SyncClock/Core"

    lateinit var alarms: AlarmSource
        private set
    lateinit var ringActivity: Class<out Activity>
        private set
    lateinit var mainActivity: Class<out Activity>
        private set
    var playSound: Boolean = true
        private set

    fun init(
        context: Context,
        alarms: AlarmSource,
        ringActivity: Class<out Activity>,
        mainActivity: Class<out Activity>,
        playSound: Boolean,
    ) {
        if (::alarms.isInitialized) return
        this.alarms = alarms
        this.ringActivity = ringActivity
        this.mainActivity = mainActivity
        this.playSound = playSound

        val app = context.applicationContext
        RingNotifications.createChannel(app)
        TimerStore.init(app)
        AlarmScheduler.scheduleAll(app, alarms.all())
        DataLayer.launch { pullRemoteState(app) }
    }

    /** Catches up on anything the other device published while we weren't running. */
    private suspend fun pullRemoteState(context: Context) {
        runCatching {
            DataLayer.remoteStates(context, SyncPaths.TIMERS)
                .mapNotNull { runCatching { SyncCodec.decode<TimerSnapshot>(it) }.getOrNull() }
                .maxByOrNull { it.updatedAt }
                ?.let(TimerStore::applyRemote)
            DataLayer.remoteStates(context, SyncPaths.ALARMS)
                .firstNotNullOfOrNull { runCatching { SyncCodec.decode<List<Alarm>>(it) }.getOrNull() }
                ?.let(alarms::onRemoteAlarms)
        }.onFailure { Log.w(TAG, "Initial sync failed", it) }
    }
}
