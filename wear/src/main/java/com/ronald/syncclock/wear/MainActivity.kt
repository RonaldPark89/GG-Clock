package com.ronald.syncclock.wear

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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.ronald.syncclock.shared.dnd.BedtimeSync
import com.ronald.syncclock.shared.dnd.DndSync
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.timer.TimerStore
import com.ronald.syncclock.wear.alarm.AlarmReplica
import com.ronald.syncclock.wear.ui.WearApp

class MainActivity : ComponentActivity() {
    private var listenerEnabled by mutableStateOf(false)
    private var dndFilter by mutableIntStateOf(0)
    private var bedtimeOn by mutableStateOf(false)
    private var canControlBedtime by mutableStateOf(false)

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
                listenerEnabled = listenerEnabled,
                dndFilter = dndFilter,
                bedtimeOn = bedtimeOn,
                canControlBedtime = canControlBedtime,
                onStartTimer = { TimerStore.start(it) },
                onToggleTimer = { timer -> toggleTimer(timer.id) },
                onAddMinute = TimerStore::addMinute,
                onRemoveTimer = TimerStore::remove,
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
    }

    private fun toggleTimer(id: String) {
        val timer = TimerStore.find(id) ?: return
        when (timer.status) {
            TimerStatus.RUNNING -> TimerStore.pause(id)
            TimerStatus.PAUSED -> TimerStore.resume(id)
            TimerStatus.RINGING -> TimerStore.remove(id)
        }
    }
}
