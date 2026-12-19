package com.ronald.syncclock.wear.ui

import com.ronald.syncclock.shared.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.Checkbox
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Picker
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.SplitToggleChip
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.ToggleChip
import androidx.wear.compose.material.rememberPickerState
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.dnd.dndLabelRes
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.ClockTimer
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.timer.TimerFormat
import com.ronald.syncclock.shared.timer.TimerMath
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

private val presetsMinutes = listOf(1, 3, 5, 10)

/** Watch status supplied by MainActivity. */
data class WatchStatus(
    val listenerEnabled: Boolean,
    val dndFilter: Int,
    val bedtimeOn: Boolean,
    val canControlBedtime: Boolean,
    val batteryUnrestricted: Boolean,
)

/** Alarm edits go to the phone; each returns false if the phone couldn't be reached. */
data class AlarmEditActions(
    val save: suspend (Alarm) -> Boolean,
    val delete: suspend (String) -> Boolean,
)

data class WatchTimerActions(
    val start: (Long) -> Unit,
    val toggle: (ClockTimer) -> Unit,
    val addMinute: (String) -> Unit,
    val remove: (String) -> Unit,
)

@Composable
fun WearApp(
    alarms: List<Alarm>,
    timers: List<ClockTimer>,
    status: WatchStatus,
    alarmActions: AlarmEditActions,
    timerActions: WatchTimerActions,
) {
    val nav = rememberSwipeDismissableNavController()
    val scope = rememberCoroutineScope()
    // The nav graph keeps the destination lambdas it was first built with, so
    // they must read state objects, not the plain values passed in here.
    val currentAlarms by rememberUpdatedState(alarms)
    val currentTimers by rememberUpdatedState(timers)
    val currentStatus by rememberUpdatedState(status)
    var draft by remember { mutableStateOf<Alarm?>(null) }
    var isNew by remember { mutableStateOf(false) }

    MaterialTheme {
        SwipeDismissableNavHost(navController = nav, startDestination = "home") {
            composable("home") {
                HomeScreen(
                    alarms = currentAlarms,
                    timers = currentTimers,
                    status = currentStatus,
                    timerActions = timerActions,
                    onAddAlarm = {
                        draft = Alarm(id = UUID.randomUUID().toString(), hour = 7, minute = 0)
                        isNew = true
                        nav.navigate("edit")
                    },
                    onEditAlarm = {
                        draft = it
                        isNew = false
                        nav.navigate("edit")
                    },
                    onToggleAlarm = { alarm, enabled ->
                        scope.launch { alarmActions.save(alarm.copy(enabled = enabled, snoozedUntil = null)) }
                    },
                )
            }
            composable("edit") {
                val current = draft ?: return@composable
                EditScreen(
                    alarm = current,
                    isNew = isNew,
                    onPickTime = { nav.navigate("time") },
                    onPickDays = { nav.navigate("days") },
                    onVibrateChange = { draft = current.copy(vibrate = it) },
                    onSave = {
                        scope.launch {
                            if (alarmActions.save(current.copy(enabled = true, snoozedUntil = null))) {
                                nav.popBackStack("home", inclusive = false)
                            }
                        }
                    },
                    onDelete = {
                        scope.launch {
                            if (alarmActions.delete(current.id)) nav.popBackStack("home", inclusive = false)
                        }
                    },
                )
            }
            composable("time") {
                val current = draft ?: return@composable
                TimeScreen(current.hour, current.minute) { h, m ->
                    draft = current.copy(hour = h, minute = m)
                    nav.popBackStack()
                }
            }
            composable("days") {
                val current = draft ?: return@composable
                DaysScreen(current.repeatDays) { draft = current.copy(repeatDays = it) }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    alarms: List<Alarm>,
    timers: List<ClockTimer>,
    status: WatchStatus,
    timerActions: WatchTimerActions,
    onAddAlarm: () -> Unit,
    onEditAlarm: (Alarm) -> Unit,
    onToggleAlarm: (Alarm, Boolean) -> Unit,
) {
    val listState = rememberScalingLazyListState()
    // Newest first, and scroll up to it when one is added: the preset buttons
    // sit below the timers, so a new timer would otherwise appear off-screen.
    val newestFirst = timers.asReversed()
    var lastCount by remember { mutableIntStateOf(timers.size) }
    LaunchedEffect(timers.size) {
        if (timers.size > lastCount) listState.animateScrollToItem(1)
        lastCount = timers.size
    }
    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
    ) {
        ScalingLazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            // Timers first: they're what you act on from the wrist.
            item { ListHeader { Text(stringResource(R.string.timers)) } }
            newestFirst.forEach { timer ->
                item(key = timer.id) { TimerChip(timer, onToggle = { timerActions.toggle(timer) }) }
                if (timer.status != TimerStatus.RINGING) {
                    item(key = "actions-${timer.id}") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CompactChip(onClick = { timerActions.addMinute(timer.id) }, label = { Text(stringResource(R.string.plus_one_minute)) })
                            CompactChip(
                                onClick = { timerActions.remove(timer.id) },
                                label = { Text(stringResource(R.string.delete)) },
                                colors = ChipDefaults.secondaryChipColors(),
                            )
                        }
                    }
                }
            }
            items(presetsMinutes.chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { m ->
                        CompactChip(
                            onClick = { timerActions.start(m * 60_000L) },
                            label = { Text(stringResource(R.string.minutes_short, m)) },
                            colors = ChipDefaults.secondaryChipColors(),
                        )
                    }
                }
            }

            item { ListHeader { Text(stringResource(R.string.alarms)) } }
            items(alarms, key = { it.id }) { alarm ->
                AlarmChip(alarm, onClick = { onEditAlarm(alarm) }, onToggle = { onToggleAlarm(alarm, it) })
            }
            item {
                Chip(
                    onClick = onAddAlarm,
                    label = { Text(stringResource(R.string.add_alarm_button)) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { ListHeader { Text(stringResource(R.string.dnd_bedtime_header)) } }
            item {
                Text(
                    listOf(
                        stringResource(R.string.dnd_status, stringResource(dndLabelRes(status.dndFilter))),
                        stringResource(
                            R.string.bedtime_status,
                            stringResource(if (status.bedtimeOn) R.string.state_on else R.string.state_off),
                        ),
                        stringResource(if (status.listenerEnabled) R.string.dnd_sync_on else R.string.dnd_permission_needed),
                        stringResource(if (status.canControlBedtime) R.string.bedtime_sync_on else R.string.bedtime_permission_needed),
                        stringResource(if (status.batteryUnrestricted) R.string.battery_unrestricted else R.string.battery_optimized),
                    ).joinToString("\n"),
                    style = MaterialTheme.typography.caption1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun EditScreen(
    alarm: Alarm,
    isNew: Boolean,
    onPickTime: () -> Unit,
    onPickDays: () -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    val listState = rememberScalingLazyListState()
    Scaffold(positionIndicator = { PositionIndicator(scalingLazyListState = listState) }) {
        ScalingLazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            item { ListHeader { Text(stringResource(if (isNew) R.string.add_alarm else R.string.edit_alarm)) } }
            item {
                Chip(
                    onClick = onPickTime,
                    label = { Text(AlarmFormat.time(alarm.hour, alarm.minute)) },
                    secondaryLabel = { Text(stringResource(R.string.time)) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Chip(
                    onClick = onPickDays,
                    label = { Text(AlarmFormat.repeat(alarm.repeatDays)) },
                    secondaryLabel = { Text(stringResource(R.string.repeat)) },
                    colors = ChipDefaults.secondaryChipColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                ToggleChip(
                    checked = alarm.vibrate,
                    onCheckedChange = onVibrateChange,
                    label = { Text(stringResource(R.string.vibrate)) },
                    toggleControl = { Switch(checked = alarm.vibrate) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item { Chip(onClick = onSave, label = { Text(stringResource(R.string.save)) }, modifier = Modifier.fillMaxWidth()) }
            if (!isNew) {
                item {
                    Chip(
                        onClick = onDelete,
                        label = { Text(stringResource(R.string.delete)) },
                        colors = ChipDefaults.secondaryChipColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeScreen(hour: Int, minute: Int, onConfirm: (Int, Int) -> Unit) {
    val hourState = rememberPickerState(initialNumberOfOptions = 24, initiallySelectedOption = hour)
    val minuteState = rememberPickerState(initialNumberOfOptions = 60, initiallySelectedOption = minute)
    var focused by remember { mutableIntStateOf(0) }
    fun two(n: Int) = n.toString().padStart(2, '0')

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.time_24h), style = MaterialTheme.typography.caption1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Picker(
                state = hourState,
                contentDescription = stringResource(R.string.hour),
                readOnly = focused != 0,
                onSelected = { focused = 0 },
                modifier = Modifier.size(width = 64.dp, height = 100.dp),
            ) { Text(two(it), style = MaterialTheme.typography.display2) }
            Text(":", style = MaterialTheme.typography.display2)
            Picker(
                state = minuteState,
                contentDescription = stringResource(R.string.minute),
                readOnly = focused != 1,
                onSelected = { focused = 1 },
                modifier = Modifier.size(width = 64.dp, height = 100.dp),
            ) { Text(two(it), style = MaterialTheme.typography.display2) }
        }
        Button(onClick = { onConfirm(hourState.selectedOption, minuteState.selectedOption) }) { Text(stringResource(R.string.ok)) }
    }
}

@Composable
private fun DaysScreen(days: Set<Int>, onChange: (Set<Int>) -> Unit) {
    val listState = rememberScalingLazyListState()
    Scaffold(positionIndicator = { PositionIndicator(scalingLazyListState = listState) }) {
        ScalingLazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            item { ListHeader { Text(stringResource(R.string.repeat_with, AlarmFormat.repeat(days))) } }
            items((1..7).toList()) { day ->
                ToggleChip(
                    checked = day in days,
                    onCheckedChange = { onChange(if (it) days + day else days - day) },
                    label = { Text(AlarmFormat.dayNameLong(day)) },
                    toggleControl = { Checkbox(checked = day in days) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TimerChip(timer: ClockTimer, onToggle: () -> Unit) {
    val ringing = timer.status == TimerStatus.RINGING
    // Only a running timer needs to tick, and only this chip redraws.
    val now = if (timer.status == TimerStatus.RUNNING) rememberNow() else System.currentTimeMillis()
    Chip(
        onClick = onToggle,
        label = { Text(if (ringing) stringResource(R.string.time_up) else TimerFormat.clock(TimerMath.remaining(timer, now))) },
        secondaryLabel = {
            Text(
                stringResource(
                    when (timer.status) {
                        TimerStatus.RUNNING -> R.string.tap_to_pause
                        TimerStatus.PAUSED -> R.string.paused_tap_to_resume
                        TimerStatus.RINGING -> R.string.tap_to_dismiss
                    },
                ),
            )
        },
        colors = if (timer.status == TimerStatus.PAUSED) ChipDefaults.secondaryChipColors() else ChipDefaults.primaryChipColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AlarmChip(alarm: Alarm, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    SplitToggleChip(
        checked = alarm.enabled,
        onCheckedChange = onToggle,
        onClick = onClick,
        label = { Text(AlarmFormat.time(alarm.hour, alarm.minute)) },
        secondaryLabel = {
            Text(listOf(AlarmFormat.repeat(alarm.repeatDays), alarm.label).filter { it.isNotBlank() }.joinToString(" · "))
        },
        toggleControl = { Switch(checked = alarm.enabled) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun rememberNow(intervalMs: Long = 500L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            now = System.currentTimeMillis()
        }
    }
    return now
}
