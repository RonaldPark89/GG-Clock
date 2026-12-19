package com.ronald.syncclock.phone.alarm

import android.content.Context
import androidx.core.content.edit
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.sync.SyncCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer

/**
 * The phone's alarm list: persisted as JSON, exposed as a flow, and kept
 * in step with AlarmManager on every change.
 */
object AlarmRepository {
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

    fun get(id: String): Alarm? = _alarms.value.find { it.id == id }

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

    private fun commit(list: List<Alarm>) {
        val sorted = list.sortedForDisplay()
        prefs().edit { putString(KEY_ALARMS, SyncCodec.json.encodeToString(serializer, sorted)) }
        _alarms.value = sorted
    }

    private fun prefs() = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun List<Alarm>.sortedForDisplay() = sortedWith(compareBy({ it.hour }, { it.minute }))
}
