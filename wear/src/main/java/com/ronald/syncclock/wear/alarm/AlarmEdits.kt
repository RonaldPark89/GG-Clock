package com.ronald.syncclock.wear.alarm

import android.content.Context
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.AlarmEvent
import com.ronald.syncclock.shared.sync.DataLayer
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths

/**
 * Alarm edits made on the watch. They go to the phone, which owns the list
 * and republishes it. Edits are refused while the phone is unreachable so the
 * two lists can't drift apart.
 */
object AlarmEdits {
    /** @return false if the phone couldn't be reached. */
    suspend fun save(context: Context, alarm: Alarm): Boolean {
        val sent = DataLayer.sendToAll(context, SyncPaths.ALARM_UPSERT, SyncCodec.encode(alarm)) > 0
        // Show it right away; the phone's republished list replaces this shortly.
        if (sent) AlarmReplica.previewEdit { list -> list.filterNot { it.id == alarm.id } + alarm }
        return sent
    }

    /** @return false if the phone couldn't be reached. */
    suspend fun delete(context: Context, id: String): Boolean {
        val sent = DataLayer.sendToAll(context, SyncPaths.ALARM_DELETE, SyncCodec.encode(AlarmEvent(id))) > 0
        if (sent) AlarmReplica.previewEdit { list -> list.filterNot { it.id == id } }
        return sent
    }
}
