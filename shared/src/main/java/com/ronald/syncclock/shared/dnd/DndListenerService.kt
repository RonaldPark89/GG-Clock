package com.ronald.syncclock.shared.dnd

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Kept running by the system once notification access is granted. Forwards
 * DND changes and sleep/bedtime mode changes to the other device.
 */
class DndListenerService : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val modeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            scope.launch { BedtimeSync.onLocalChange(applicationContext) }
        }
    }

    override fun onListenerConnected() {
        val uri = if (BedtimeSync.isWatch(this)) BedtimeSync.watchBedtimeUri else BedtimeSync.samsungModeUri
        contentResolver.registerContentObserver(uri, false, modeObserver)
    }

    override fun onListenerDisconnected() {
        contentResolver.unregisterContentObserver(modeObserver)
    }

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        scope.launch { DndSync.onLocalChange(applicationContext, interruptionFilter) }
    }

    override fun onDestroy() {
        contentResolver.unregisterContentObserver(modeObserver)
        scope.cancel()
        super.onDestroy()
    }
}
