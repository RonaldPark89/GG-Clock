package com.ronald.syncclock.shared.sync

import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.ronald.syncclock.shared.core.SyncClockCore
import com.ronald.syncclock.shared.dnd.BedtimeSync
import com.ronald.syncclock.shared.dnd.DndSync
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.AlarmEvent
import com.ronald.syncclock.shared.model.BedtimeState
import com.ronald.syncclock.shared.model.DndState
import com.ronald.syncclock.shared.model.TimerSnapshot
import com.ronald.syncclock.shared.ring.RingService
import com.ronald.syncclock.shared.timer.TimerStore

/** Receives everything the other device sends. */
class SyncListenerService : WearableListenerService() {

    override fun onMessageReceived(event: MessageEvent) {
        when (event.path) {
            SyncPaths.DND_CHANGED ->
                decode<DndState>(event.data)?.let { DndSync.applyRemote(applicationContext, it) }
            SyncPaths.BEDTIME_CHANGED ->
                decode<BedtimeState>(event.data)?.let { BedtimeSync.applyRemote(applicationContext, it) }
            SyncPaths.ALARM_DISMISS ->
                decode<AlarmEvent>(event.data)?.let { RingService.stopForRemote(it.alarmId) }
            SyncPaths.ALARM_UPSERT ->
                decode<Alarm>(event.data)?.let(SyncClockCore.alarms::upsertFromRemote)
            SyncPaths.ALARM_DELETE ->
                decode<AlarmEvent>(event.data)?.let { SyncClockCore.alarms.deleteFromRemote(it.alarmId) }
            SyncPaths.ALARM_SNOOZE ->
                decode<AlarmEvent>(event.data)?.let {
                    SyncClockCore.alarms.snooze(it.alarmId)
                    RingService.stopForRemote(it.alarmId)
                }
        }
    }

    override fun onDataChanged(events: DataEventBuffer) {
        val local = DataLayer.localNodeIdBlocking(this)
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val item = event.dataItem
            if (item.uri.host == local) continue
            val payload = DataLayer.payloadOf(item) ?: continue
            when (item.uri.path) {
                SyncPaths.ALARMS -> decode<List<Alarm>>(payload)?.let(SyncClockCore.alarms::onRemoteAlarms)
                SyncPaths.TIMERS -> decode<TimerSnapshot>(payload)?.let(TimerStore::applyRemote)
            }
        }
    }

    private inline fun <reified T> decode(bytes: ByteArray): T? =
        runCatching { SyncCodec.decode<T>(bytes) }
            .onFailure { Log.w("SyncClock/Sync", "Bad payload", it) }
            .getOrNull()
}
