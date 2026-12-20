package com.ronald.syncclock.phone

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ActivityNotFoundException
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
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.ronald.syncclock.phone.alarm.AlarmRepository
import com.ronald.syncclock.phone.ui.AlarmActions
import com.ronald.syncclock.phone.ui.DndActions
import com.ronald.syncclock.phone.ui.PhoneStatus
import com.ronald.syncclock.phone.ui.SyncClockApp
import com.ronald.syncclock.phone.ui.SyncClockTheme
import com.ronald.syncclock.phone.ui.TimerActions
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.alarm.AlarmTime
import com.ronald.syncclock.shared.dnd.BedtimeSync
import com.ronald.syncclock.shared.dnd.DndSync
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.timer.TimerStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.google.android.gms.wearable.Wearable

class MainActivity : ComponentActivity() {
    private var status by mutableStateOf(
        PhoneStatus(listenerEnabled = false, dndFilter = 0, fullScreenAllowed = true, sleepModeOn = null, canControlSleepMode = false,
            batteryUnrestricted = true),
    )

    // Keep the DND / sleep mode display live while the screen is visible.
    private val dndReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshStatus()
    }
    private val automaticObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refreshStatus()
    }

    private val timerActions = TimerActions(
        start = { TimerStore.start(it) },
        pause = TimerStore::pause,
        resume = TimerStore::resume,
        addMinute = TimerStore::addMinute,
        remove = TimerStore::remove,
    )

    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        setContent {
            val alarms by AlarmRepository.alarms.collectAsState()
            val timers by TimerStore.snapshot.collectAsState()
            SyncClockTheme {
                SyncClockApp(
                    alarms = alarms,
                    timers = timers.timers,
                    status = status,
                    alarmActions = AlarmActions(
                        save = { saveAlarm(it.copy(enabled = true)) },
                        toggle = { alarm, enabled -> saveAlarm(alarm.copy(enabled = enabled)) },
                        delete = { AlarmRepository.delete(it) },
                    ),
                    timerActions = timerActions,
                    dndActions = DndActions(
                        toggleDnd = ::toggleDnd,
                        toggleSleepMode = { BedtimeSync.togglePhoneSleepMode(this) },
                        openNotificationAccess = ::openNotificationAccess,
                        openOverlaySettings = ::openOverlaySettings,
                        requestBatteryExemption = ::requestBatteryExemption,
                        openFullScreenSettings = ::openFullScreenSettings,
                        syncNow = ::syncDndNow,
                        openSponsor = { startActivity(Intent(Intent.ACTION_VIEW, SPONSOR_URL.toUri())) },
                    ),
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this, dndReceiver,
            IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        contentResolver.registerContentObserver(BedtimeSync.samsungModeUri, false, automaticObserver)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onStop() {
        unregisterReceiver(dndReceiver)
        contentResolver.unregisterContentObserver(automaticObserver)
        super.onStop()
    }

    private fun refreshStatus() {
        val nm = getSystemService(NotificationManager::class.java)
        status = PhoneStatus(
            listenerEnabled = DndSync.isListenerEnabled(this),
            dndFilter = DndSync.currentFilter(this),
            fullScreenAllowed = Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent(),
            sleepModeOn = BedtimeSync.isPhoneSleepModeOn(this),
            canControlSleepMode = BedtimeSync.canControlPhoneSleepMode(this),
            batteryUnrestricted = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName),
            watchConnected = status.watchConnected,
        )
        lifecycleScope.launch {
            val connected = runCatching { Wearable.getNodeClient(this@MainActivity).connectedNodes.await().isNotEmpty() }
                .getOrNull()
            status = status.copy(watchConnected = connected)
        }
    }

    /** Phone DND; the listener service then sends the change to the watch. */
    private fun toggleDnd() {
        val nm = getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) {
            openNotificationAccess()
            return
        }
        val on = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        try {
            nm.setInterruptionFilter(
                if (on) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            )
        } catch (e: SecurityException) {
            android.util.Log.w("SyncClock/Dnd", "DND access was revoked", e)
        }
        refreshStatus()
    }

    /** Saves an edit or toggle; clears any pending snooze and says when it will ring. */
    private fun saveAlarm(alarm: Alarm) {
        val saved = alarm.copy(snoozedUntil = null)
        AlarmRepository.upsert(saved)
        if (saved.enabled) {
            AlarmTime.nextTrigger(saved)?.let { next ->
                val message = AlarmFormat.untilRing(System.currentTimeMillis(), next.toInstant().toEpochMilli())
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openNotificationAccess() {
        val component = DndSync.listenerComponent(this).flattenToString()
        val detail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
        } else null
        try {
            startActivity(detail ?: Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun openFullScreenSettings() {
        if (Build.VERSION.SDK_INT >= 34) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, "package:$packageName".toUri()),
            )
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryExemption() {
        startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:$packageName".toUri()))
    }

    private fun openOverlaySettings() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri()))
    }

    private fun syncDndNow() {
        refreshStatus()
        lifecycleScope.launch {
            DndSync.onLocalChange(applicationContext, status.dndFilter, force = true)
            BedtimeSync.onLocalChange(applicationContext, force = true)
        }
    }

    companion object {
        private const val SPONSOR_URL = "https://github.com/sponsors/RonaldPark89"
    }
}
