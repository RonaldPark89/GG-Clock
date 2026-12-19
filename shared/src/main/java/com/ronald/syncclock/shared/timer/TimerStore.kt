package com.ronald.syncclock.shared.timer

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.ronald.syncclock.shared.core.SyncClockReceiver
import com.ronald.syncclock.shared.model.ClockTimer
import com.ronald.syncclock.shared.model.TimerSnapshot
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.sync.DataLayer
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Timers on this device, kept in step with the other device: every local
 * change is published, and newer remote snapshots replace the local one.
 * Each device schedules its own exact alarm for running timers, so both ring
 * even if a sync message is late.
 */
object TimerStore {
    private const val TAG = "SyncClock/Timer"
    private const val PREFS = "timers"
    private const val KEY_SNAPSHOT = "snapshot"

    private lateinit var appContext: Context
    private val _snapshot = MutableStateFlow(TimerSnapshot())
    val snapshot: StateFlow<TimerSnapshot> = _snapshot.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        _snapshot.value = prefs().getString(KEY_SNAPSHOT, null)
            ?.let { runCatching { SyncCodec.json.decodeFromString(TimerSnapshot.serializer(), it) }.getOrNull() }
            ?: TimerSnapshot()
        rescheduleAll()
    }

    fun find(id: String): ClockTimer? = _snapshot.value.timers.find { it.id == id }

    fun start(durationMs: Long, label: String = "") {
        val now = System.currentTimeMillis()
        update { it + TimerMath.start(UUID.randomUUID().toString(), durationMs, label, now) }
    }

    fun pause(id: String) = modify(id) { TimerMath.pause(it, System.currentTimeMillis()) }
    fun resume(id: String) = modify(id) { TimerMath.resume(it, System.currentTimeMillis()) }
    fun addMinute(id: String) = modify(id) { TimerMath.addMinute(it, System.currentTimeMillis()) }
    fun markRinging(id: String) = modify(id) { TimerMath.ringing(it) }
    fun remove(id: String) = update { list -> list.filterNot { it.id == id } }

    @Synchronized
    fun applyRemote(remote: TimerSnapshot) {
        if (remote.updatedAt <= _snapshot.value.updatedAt) return
        commit(remote, publish = false)
    }

    fun rescheduleAll() {
        _snapshot.value.timers.forEach(::schedule)
    }

    private fun modify(id: String, transform: (ClockTimer) -> ClockTimer) =
        update { list -> list.map { if (it.id == id) transform(it) else it } }

    @Synchronized
    private fun update(transform: (List<ClockTimer>) -> List<ClockTimer>) {
        val current = _snapshot.value
        val next = TimerSnapshot(
            timers = transform(current.timers),
            updatedAt = maxOf(System.currentTimeMillis(), current.updatedAt + 1),
        )
        commit(next, publish = true)
    }

    private fun commit(next: TimerSnapshot, publish: Boolean) {
        val old = _snapshot.value
        prefs().edit { putString(KEY_SNAPSHOT, SyncCodec.json.encodeToString(TimerSnapshot.serializer(), next)) }
        _snapshot.value = next

        val ids = next.timers.map { it.id }.toSet()
        old.timers.filter { it.id !in ids }.forEach { cancel(it.id) }
        next.timers.forEach(::schedule)

        if (publish) DataLayer.putState(appContext, SyncPaths.TIMERS, SyncCodec.encode(next))
    }

    private fun schedule(timer: ClockTimer) {
        when (timer.status) {
            TimerStatus.RUNNING -> scheduleExact(timer.id, timer.endsAt ?: return)
            TimerStatus.PAUSED -> cancel(timer.id)
            // Already fired (here or on the other device); leave our own alarm alone.
            TimerStatus.RINGING -> Unit
        }
    }

    private fun scheduleExact(id: String, at: Long) {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
        val fire = SyncClockReceiver.timerFirePendingIntent(appContext, id)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Could not schedule timer $id", e)
        }
    }

    private fun cancel(id: String) {
        appContext.getSystemService(AlarmManager::class.java)
            .cancel(SyncClockReceiver.timerFirePendingIntent(appContext, id))
    }

    private fun prefs() = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
