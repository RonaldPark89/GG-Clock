package com.ronald.syncclock.shared.dnd

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.ronald.syncclock.shared.model.DndState
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths

/** Receives DND changes from the paired device. */
class DndMessageService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != SyncPaths.DND_CHANGED) return
        val state = runCatching { SyncCodec.decode<DndState>(event.data) }
            .getOrElse {
                Log.w("SyncClock/Dnd", "Bad DND payload", it)
                return
            }
        DndSync.applyRemote(applicationContext, state)
    }
}
