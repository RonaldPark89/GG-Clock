@file:OptIn(ExperimentalMaterial3Api::class)

package com.ronald.syncclock.phone.ui

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.ClockTimer
import java.util.UUID

/** Phone UI state supplied by MainActivity. */
data class PhoneStatus(
    val listenerEnabled: Boolean,
    val dndFilter: Int,
    val fullScreenAllowed: Boolean,
    /** Phone sleep mode; null if it can't be detected on this device. */
    val sleepModeOn: Boolean?,
    /** Whether the app may start Samsung's sleep mode from the background. */
    val canControlSleepMode: Boolean,
    /** Exempt from battery optimization, so Samsung won't put the app to sleep. */
    val batteryUnrestricted: Boolean,
)

private enum class Tab(@StringRes val title: Int, val icon: Int) {
    Alarms(R.string.alarms, R.drawable.ic_alarm),
    Timers(R.string.timers, R.drawable.ic_timer),
}

@Composable
fun SyncClockApp(
    alarms: List<Alarm>,
    timers: List<ClockTimer>,
    status: PhoneStatus,
    onSaveAlarm: (Alarm) -> Unit,
    onToggleAlarm: (Alarm, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    timerActions: TimerActions,
    onOpenNotificationAccess: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onSyncDndNow: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Alarms) }
    var editing by remember { mutableStateOf<Alarm?>(null) }

    val current = editing
    if (current != null) {
        AlarmEditScreen(
            initial = current,
            isNew = alarms.none { it.id == current.id },
            onSave = { onSaveAlarm(it); editing = null },
            onDelete = { onDeleteAlarm(current.id); editing = null },
            onCancel = { editing = null },
        )
        return
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(tab.title)) }) },
        floatingActionButton = {
            if (tab == Tab.Alarms) {
                FloatingActionButton(onClick = {
                    editing = Alarm(id = UUID.randomUUID().toString(), hour = 7, minute = 0)
                }) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_alarm)) }
            }
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(painterResource(t.icon), contentDescription = null) },
                        label = { Text(stringResource(t.title)) },
                    )
                }
            }
        },
    ) { padding ->
        when (tab) {
            Tab.Alarms -> AlarmListScreen(
                alarms = alarms,
                contentPadding = padding,
                onEdit = { editing = it },
                onToggle = onToggleAlarm,
                statusCards = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!status.batteryUnrestricted) BatteryCard(onRequestBatteryExemption)
                        if (!status.fullScreenAllowed) FullScreenPermissionCard(onOpenFullScreenSettings)
                        DndCard(status, onOpenNotificationAccess, onSyncDndNow, onOpenOverlaySettings)
                    }
                },
            )
            Tab.Timers -> TimerScreen(timers = timers, contentPadding = padding, actions = timerActions)
        }
    }
}
