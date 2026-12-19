package com.ronald.syncclock.wear.alarm

import android.content.Context
import androidx.core.content.edit
import com.ronald.syncclock.shared.alarm.AlarmRules
import com.ronald.syncclock.shared.alarm.AlarmScheduler
import com.ronald.syncclock.shared.core.AlarmSource
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.sync.SyncCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer

/**
 * The watch's copy of the phone's alarms. Replaced whenever the phone
 * publishes; updated locally on fire/snooze so it keeps working offline.
 */
object AlarmReplica : AlarmSource {
    private const val PREFS = "alarm_replica"
    private const val KEY_ALARMS = "alarms_json"
    private val serializer = ListSerializer(Alarm.serializer())

    private lateinit var appContext: Context
    private val _alarms = MutableStateFlow<List<Alarm>>(emptyList())
    val alarms: StateFlow<List<Alarm>> = _alarms.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        _alarms.value = prefs().getString(KEY_ALARMS, null)
            ?.let { runCatching { SyncCodec.json.decodeFromString(serializer, it) }.getOrNull() }
            .orEmpty()
    }

    override fun get(id: String): Alarm? = _alarms.value.find { it.id == id }

    override fun all(): List<Alarm> = _alarms.value

    override fun onFired(id: String) = updateOne(id, AlarmRules::afterFired)

    override fun snooze(id: String) = updateOne(id) { AlarmRules.snoozed(it, System.currentTimeMillis()) }

    @Synchronized
    override fun onRemoteAlarms(alarms: List<Alarm>) {
        val old = _alarms.value
        save(alarms)
        AlarmScheduler.reconcile(appContext, old, alarms)
    }

    /** Applies a local edit ahead of the phone's republished list. */
    fun previewEdit(transform: (List<Alarm>) -> List<Alarm>) {
        onRemoteAlarms(transform(_alarms.value).sortedWith(compareBy({ it.hour }, { it.minute })))
    }

    @Synchronized
    private fun updateOne(id: String, transform: (Alarm) -> Alarm) {
        val updated = get(id)?.let(transform) ?: return
        save(_alarms.value.map { if (it.id == id) updated else it })
        AlarmScheduler.schedule(appContext, updated)
    }

    private fun save(list: List<Alarm>) {
        prefs().edit { putString(KEY_ALARMS, SyncCodec.json.encodeToString(serializer, list)) }
        _alarms.value = list
    }

    private fun prefs() = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
