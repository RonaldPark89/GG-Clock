package app.ggclock.shared.sync

import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import app.ggclock.shared.core.GGClockCore
import app.ggclock.shared.dnd.BedtimeSync
import app.ggclock.shared.dnd.DndSync
import app.ggclock.shared.model.Alarm
import app.ggclock.shared.model.AlarmEvent
import app.ggclock.shared.model.BedtimeState
import app.ggclock.shared.model.DndState
import app.ggclock.shared.model.TimerSnapshot
import app.ggclock.shared.ring.RingService
import app.ggclock.shared.timer.TimerStore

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
                decode<Alarm>(event.data)?.let(GGClockCore.alarms::upsertFromRemote)
            SyncPaths.ALARM_DELETE ->
                decode<AlarmEvent>(event.data)?.let { GGClockCore.alarms.deleteFromRemote(it.alarmId) }
            SyncPaths.ALARM_SNOOZE ->
                decode<AlarmEvent>(event.data)?.let {
                    GGClockCore.alarms.snooze(it.alarmId)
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
                SyncPaths.ALARMS -> decode<List<Alarm>>(payload)?.let(GGClockCore.alarms::onRemoteAlarms)
                SyncPaths.TIMERS -> decode<TimerSnapshot>(payload)?.let(TimerStore::applyRemote)
            }
        }
    }

    private inline fun <reified T> decode(bytes: ByteArray): T? =
        runCatching { SyncCodec.decode<T>(bytes) }
            .onFailure { Log.w("GGClock/Sync", "Bad payload", it) }
            .getOrNull()
}
