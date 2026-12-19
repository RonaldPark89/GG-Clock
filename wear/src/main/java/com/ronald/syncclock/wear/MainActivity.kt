package com.ronald.syncclock.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.ronald.syncclock.shared.dnd.DndSync
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.timer.TimerStore
import com.ronald.syncclock.wear.alarm.AlarmReplica
import com.ronald.syncclock.wear.ui.WearApp

class MainActivity : ComponentActivity() {
    private var listenerEnabled by mutableStateOf(false)
    private var dndFilter by mutableIntStateOf(0)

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
                onStartTimer = { TimerStore.start(it) },
                onToggleTimer = { timer -> toggleTimer(timer.id) },
                onAddMinute = TimerStore::addMinute,
                onRemoveTimer = TimerStore::remove,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        listenerEnabled = DndSync.isListenerEnabled(this)
        dndFilter = DndSync.currentFilter(this)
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
