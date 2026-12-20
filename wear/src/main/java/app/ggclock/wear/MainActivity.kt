package app.ggclock.wear

import app.ggclock.shared.R
import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import app.ggclock.shared.alarm.AlarmFormat
import app.ggclock.shared.alarm.AlarmTime
import app.ggclock.shared.dnd.BedtimeSync
import app.ggclock.shared.dnd.DndSync
import app.ggclock.shared.model.Alarm
import app.ggclock.shared.model.TimerStatus
import app.ggclock.shared.timer.TimerStore
import app.ggclock.wear.alarm.AlarmEdits
import app.ggclock.wear.alarm.AlarmReplica
import app.ggclock.wear.ui.AlarmEditActions
import app.ggclock.wear.ui.StatusActions
import app.ggclock.wear.ui.WatchStatus
import app.ggclock.wear.ui.WatchTimerActions
import app.ggclock.wear.ui.WearApp

class MainActivity : ComponentActivity() {
    private var listenerEnabled by mutableStateOf(false)
    private var dndFilter by mutableIntStateOf(0)
    private var bedtimeOn by mutableStateOf(false)
    private var canControlBedtime by mutableStateOf(false)
    private var batteryUnrestricted by mutableStateOf(true)

    private val dndReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshStatus()
    }
    private val bedtimeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refreshStatus()
    }

    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val alarms by AlarmReplica.alarms.collectAsState()
            val timers by TimerStore.snapshot.collectAsState()
            WearApp(
                alarms = alarms,
                timers = timers.timers,
                status = WatchStatus(listenerEnabled, dndFilter, bedtimeOn, canControlBedtime, batteryUnrestricted),
                alarmActions = AlarmEditActions(
                    save = { alarm -> reportSend(AlarmEdits.save(applicationContext, alarm), alarm) },
                    delete = { id -> reportSend(AlarmEdits.delete(applicationContext, id), null) },
                ),
                timerActions = WatchTimerActions(
                    start = { TimerStore.start(it) },
                    toggle = { timer -> toggleTimer(timer.id) },
                    addMinute = TimerStore::addMinute,
                    remove = TimerStore::remove,
                ),
                statusActions = StatusActions(
                    toggleDnd = ::toggleDnd,
                    toggleBedtime = ::toggleBedtime,
                ),
            )
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this, dndReceiver,
            IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        contentResolver.registerContentObserver(BedtimeSync.watchBedtimeUri, false, bedtimeObserver)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onStop() {
        unregisterReceiver(dndReceiver)
        contentResolver.unregisterContentObserver(bedtimeObserver)
        super.onStop()
    }

    private fun refreshStatus() {
        listenerEnabled = DndSync.isListenerEnabled(this)
        dndFilter = DndSync.currentFilter(this)
        bedtimeOn = BedtimeSync.isWatchBedtimeOn(this)
        canControlBedtime = BedtimeSync.canControlWatchBedtime(this)
        batteryUnrestricted = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
    }

    /** Shows the outcome of an alarm edit sent to the phone; returns [sent]. */
    private fun reportSend(sent: Boolean, saved: Alarm?): Boolean {
        val message = when {
            !sent -> getString(R.string.phone_unreachable)
            saved == null -> getString(R.string.deleted)
            !saved.enabled -> getString(R.string.alarm_turned_off)
            else -> AlarmTime.nextTrigger(saved)
                ?.let { AlarmFormat.untilRing(System.currentTimeMillis(), it.toInstant().toEpochMilli()) }
                ?: getString(R.string.saved)
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        return sent
    }

    private fun toggleTimer(id: String) {
        val timer = TimerStore.find(id) ?: return
        when (timer.status) {
            TimerStatus.RUNNING -> TimerStore.pause(id)
            TimerStatus.PAUSED -> TimerStore.resume(id)
            TimerStatus.RINGING -> TimerStore.remove(id)
        }
    }

    /** DND on the watch; the listener service then sends the change to the phone. */
    private fun toggleDnd() {
        val nm = getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) {
            Toast.makeText(this, getString(R.string.dnd_permission_needed), Toast.LENGTH_LONG).show()
            return
        }
        val on = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        try {
            nm.setInterruptionFilter(
                if (on) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            )
        } catch (e: SecurityException) {
            android.util.Log.w("GGClock/Dnd", "DND access was revoked", e)
        }
        refreshStatus()
    }

    /** Watch bedtime mode; the listener service's observer sends it to the phone. */
    private fun toggleBedtime() {
        if (!BedtimeSync.canControlWatchBedtime(this)) {
            Toast.makeText(this, getString(R.string.bedtime_permission_needed), Toast.LENGTH_LONG).show()
            return
        }
        BedtimeSync.setWatchBedtime(this, !BedtimeSync.isWatchBedtimeOn(this))
        refreshStatus()
    }
}
