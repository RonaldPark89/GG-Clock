package com.ronald.syncclock.shared.sync

import android.content.Context
import androidx.core.net.toUri
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** Thin helpers over the Wearable Data Layer. */
object DataLayer {
    private const val TAG = "SyncClock/Sync"
    private const val KEY_SENT_AT = "sent_at"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedLocalNodeId: String? = null

    fun launch(block: suspend () -> Unit) {
        scope.launch { block() }
    }

    /** Sends a one-shot message to every connected device; returns how many accepted it. */
    suspend fun sendToAll(context: Context, path: String, payload: ByteArray): Int {
        val nodes = runCatching { Wearable.getNodeClient(context).connectedNodes.await() }
            .getOrElse {
                Log.w(TAG, "Could not list connected devices", it)
                return 0
            }
        if (nodes.isEmpty()) Log.i(TAG, "No connected device; $path not sent")
        val messages = Wearable.getMessageClient(context)
        return nodes.count { node ->
            runCatching { messages.sendMessage(node.id, path, payload).await() }
                .onSuccess { Log.i(TAG, "Sent $path to ${node.displayName}") }
                .onFailure { Log.w(TAG, "Sending $path to ${node.displayName} failed", it) }
                .isSuccess
        }
    }

    fun sendToAllAsync(context: Context, path: String, payload: ByteArray) {
        val app = context.applicationContext
        launch { sendToAll(app, path, payload) }
    }

    /** Publishes replicated state. The other device gets it now or on reconnect. */
    fun putState(context: Context, path: String, payload: ByteArray) {
        val request = PutDataMapRequest.create(path).apply {
            dataMap.putByteArray(SyncPaths.KEY_PAYLOAD, payload)
            // Always changes, so the other side is notified even for equal payloads.
            dataMap.putLong(KEY_SENT_AT, System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        Wearable.getDataClient(context).putDataItem(request)
            .addOnFailureListener { Log.w(TAG, "Publishing $path failed", it) }
    }

    fun payloadOf(item: DataItem): ByteArray? =
        DataMapItem.fromDataItem(item).dataMap.getByteArray(SyncPaths.KEY_PAYLOAD)

    /** For WearableListenerService callbacks, which run off the main thread. */
    fun localNodeIdBlocking(context: Context): String? =
        cachedLocalNodeId ?: runCatching { Tasks.await(Wearable.getNodeClient(context).localNode).id }
            .getOrNull()
            ?.also { cachedLocalNodeId = it }

    private suspend fun localNodeId(context: Context): String =
        cachedLocalNodeId ?: Wearable.getNodeClient(context).localNode.await().id
            .also { cachedLocalNodeId = it }

    /** Payloads published at [path] by other devices. */
    suspend fun remoteStates(context: Context, path: String): List<ByteArray> {
        val local = localNodeId(context)
        val buffer = Wearable.getDataClient(context).getDataItems("wear://*$path".toUri()).await()
        return try {
            buffer.filter { it.uri.host != local }.mapNotNull { payloadOf(it) }
        } finally {
            buffer.release()
        }
    }
}
