@file:OptIn(ExperimentalMaterial3Api::class)

package com.ronald.syncclock.phone.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmSounds
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.ClockTimer
import java.util.UUID

/** Alarm edits from the phone UI. */
data class AlarmActions(
    val save: (Alarm) -> Unit,
    val toggle: (Alarm, Boolean) -> Unit,
    val delete: (String) -> Unit,
)

/** Same three sections, in the same order, as the watch. */
private enum class Tab(@StringRes val label: Int, @StringRes val title: Int, val icon: ImageVector, val accent: Color, val dim: Color) {
    Timer(R.string.tab_timer, R.string.tab_timer, Symbols.Timer, Palette.timer, Palette.timerDim),
    Alarm(R.string.tab_alarm, R.string.tab_alarm, Symbols.Alarm, Palette.alarm, Palette.alarmDim),
    Dnd(R.string.tab_dnd, R.string.dnd_title, Symbols.Dnd, Palette.mode, Palette.modeDim),
}

@Composable
fun SyncClockApp(
    alarms: List<Alarm>,
    timers: List<ClockTimer>,
    status: PhoneStatus,
    alarmActions: AlarmActions,
    timerActions: TimerActions,
    dndActions: DndActions,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Timer) }
    var settingTimer by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Alarm?>(null) }

    if (settingTimer) {
        SetTimerScreen(onStart = { timerActions.start(it); settingTimer = false }, onBack = { settingTimer = false })
        return
    }
    editing?.let { current ->
        SetAlarmScreen(
            initial = current,
            isNew = alarms.none { it.id == current.id },
            onSave = { alarmActions.save(it); editing = null },
            onDelete = { alarmActions.delete(current.id); editing = null },
            onBack = { editing = null },
        )
        return
    }

    Scaffold(
        containerColor = Palette.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(tab.title), fontSize = 26.sp, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.background),
            )
        },
        floatingActionButton = {
            if (tab == Tab.Alarm) {
                FloatingActionButton(
                    onClick = {
                        editing = Alarm(
                            id = UUID.randomUUID().toString(), hour = 7, minute = 0, repeatDays = (1..5).toSet(),
                            sound = AlarmSounds.DEFAULT_FOR_NEW,
                        )
                    },
                    containerColor = Palette.alarm,
                    contentColor = Palette.onAlarm,
                    shape = RoundedCornerShape(22.dp),
                ) { SymbolIcon(Symbols.Add, tint = Palette.onAlarm, size = 28.dp, contentDescription = stringResource(R.string.add_alarm)) }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Palette.navBar) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { SymbolIcon(t.icon, tint = if (tab == t) t.accent else Palette.faint) },
                        label = { Text(stringResource(t.label), fontWeight = if (tab == t) FontWeight.Bold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = t.dim,
                            selectedTextColor = t.accent,
                            unselectedTextColor = Palette.faint,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        when (tab) {
            Tab.Timer -> TimerTab(timers, timerActions, onCustom = { settingTimer = true }, contentPadding = padding)
            Tab.Alarm -> AlarmTab(alarms, onEdit = { editing = it }, onToggle = alarmActions.toggle, contentPadding = padding)
            Tab.Dnd -> DndTab(status, dndActions, contentPadding = padding)
        }
    }
}
