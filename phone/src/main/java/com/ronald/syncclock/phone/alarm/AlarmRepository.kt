package com.ronald.syncclock.phone.alarm

import android.content.Context
import androidx.core.content.edit
import com.ronald.syncclock.shared.alarm.AlarmRules
import com.ronald.syncclock.shared.alarm.AlarmScheduler
import com.ronald.syncclock.shared.core.AlarmSource
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.sync.DataLayer
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer

/**
 * The phone's alarm list and the source of truth for both devices. Every
 * change is persisted, scheduled with AlarmManager, and published to the watch.
 */
object AlarmRepository : AlarmSource {
    private const val PREFS = "alarms"
    private const val KEY_ALARMS = "alarms_json"
    private val serializer = ListSerializer(Alarm.serializer())

    private lateinit var appContext: Context
    private val _alarms = MutableStateFlow<List<Alarm>>(emptyList())
    val alarms: StateFlow<List<Alarm>> = _alarms.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        val stored = prefs().getString(KEY_ALARMS, null)
        _alarms.value = stored
            ?.let { runCatching { SyncCodec.json.decodeFromString(serializer, it) }.getOrNull() }
            .orEmpty()
            .sortedForDisplay()
    }

    override fun get(id: String): Alarm? = _alarms.value.find { it.id == id }

    override fun all(): List<Alarm> = _alarms.value

    override fun onFired(id: String) {
        get(id)?.let { upsert(AlarmRules.afterFired(it)) }
    }

    override fun snooze(id: String) {
        get(id)?.let { upsert(AlarmRules.snoozed(it, System.currentTimeMillis())) }
    }

    override fun upsertFromRemote(alarm: Alarm) = upsert(alarm.copy(snoozedUntil = null))

    override fun deleteFromRemote(id: String) = delete(id)

    @Synchronized
    fun upsert(alarm: Alarm) {
        commit(_alarms.value.filterNot { it.id == alarm.id } + alarm)
        AlarmScheduler.schedule(appContext, alarm)
    }

    @Synchronized
    fun delete(id: String) {
        commit(_alarms.value.filterNot { it.id == id })
        AlarmScheduler.cancel(appContext, id)
    }

    /** Sends the full list to the watch. */
    fun publish() {
        DataLayer.putState(appContext, SyncPaths.ALARMS, SyncCodec.json.encodeToString(serializer, _alarms.value).encodeToByteArray())
    }

    private fun commit(list: List<Alarm>) {
        val sorted = list.sortedForDisplay()
        prefs().edit { putString(KEY_ALARMS, SyncCodec.json.encodeToString(serializer, sorted)) }
        _alarms.value = sorted
        publish()
    }

    private fun prefs() = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun List<Alarm>.sortedForDisplay() = sortedWith(compareBy({ it.hour }, { it.minute }))
}
