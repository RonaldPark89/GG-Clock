package com.ronald.syncclock.shared.dnd

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.google.android.gms.wearable.Wearable
import com.ronald.syncclock.shared.model.DndState
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths
import kotlinx.coroutines.tasks.await

/**
 * Two-way Do Not Disturb sync between phone and watch.
 *
 * Loop prevention: when a remote change is applied locally, the resulting
 * onInterruptionFilterChanged callback is recognised as an echo and not sent
 * back. Stale messages (older than the last local change) are ignored.
 */
object DndSync {
    private const val TAG = "SyncClock/Dnd"
    private const val PREFS = "dnd_sync"
    private const val KEY_LAST_CHANGE_AT = "last_change_at"
    private const val KEY_APPLIED_FILTER = "applied_filter"
    private const val KEY_APPLIED_AT = "applied_at"
    private const val ECHO_WINDOW_MS = 5_000L

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun listenerComponent(context: Context) =
        ComponentName(context, DndListenerService::class.java)

    /** True when the user has granted notification access to this app. */
    fun isListenerEnabled(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)

    fun currentFilter(context: Context): Int =
        context.getSystemService(NotificationManager::class.java).currentInterruptionFilter

    /**
     * Called when DND changed on this device. Sends the new state to the
     * other device unless it is the echo of a change we just applied.
     *
     * @param force send even if it looks like an echo (manual "sync now").
     */
    suspend fun onLocalChange(context: Context, filter: Int, force: Boolean = false) {
        val prefs = prefs(context)
        val now = System.currentTimeMillis()

        val isEcho = filter == prefs.getInt(KEY_APPLIED_FILTER, -1) &&
            now - prefs.getLong(KEY_APPLIED_AT, 0L) < ECHO_WINDOW_MS
        if (isEcho && !force) {
            Log.d(TAG, "Ignoring echo of remote change: filter=$filter")
            return
        }

        prefs.edit { putLong(KEY_LAST_CHANGE_AT, now) }
        val payload = SyncCodec.encode(DndState(filter = filter, changedAt = now))

        val nodes = Wearable.getNodeClient(context).connectedNodes.await()
        val messages = Wearable.getMessageClient(context)
        if (nodes.isEmpty()) Log.i(TAG, "No connected device; DND change not sent")
        for (node in nodes) {
            runCatching { messages.sendMessage(node.id, SyncPaths.DND_CHANGED, payload).await() }
                .onSuccess { Log.i(TAG, "Sent filter=$filter to ${node.displayName}") }
                .onFailure { Log.w(TAG, "Send to ${node.displayName} failed", it) }
        }
    }

    /** Applies a DND change received from the other device. */
    fun applyRemote(context: Context, state: DndState) {
        val prefs = prefs(context)
        if (state.changedAt < prefs.getLong(KEY_LAST_CHANGE_AT, 0L)) {
            Log.d(TAG, "Ignoring stale remote change: $state")
            return
        }

        val nm = context.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) {
            Log.w(TAG, "No DND access; cannot apply $state")
            return
        }

        prefs.edit { putLong(KEY_LAST_CHANGE_AT, state.changedAt) }
        if (nm.currentInterruptionFilter == state.filter) return

        prefs.edit {
            putInt(KEY_APPLIED_FILTER, state.filter)
            putLong(KEY_APPLIED_AT, System.currentTimeMillis())
        }
        runCatching { nm.setInterruptionFilter(state.filter) }
            .onSuccess { Log.i(TAG, "Applied remote filter=${state.filter}") }
            .onFailure { Log.w(TAG, "setInterruptionFilter(${state.filter}) failed", it) }
    }
}
