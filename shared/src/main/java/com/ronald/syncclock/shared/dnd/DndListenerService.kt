package com.ronald.syncclock.shared.dnd

import android.service.notification.NotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Watches this device's DND state and forwards changes to the paired device. */
class DndListenerService : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        scope.launch { DndSync.onLocalChange(applicationContext, interruptionFilter) }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
