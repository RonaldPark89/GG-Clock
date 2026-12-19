package com.ronald.syncclock.wear.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.dnd.dndLabel
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.ClockTimer
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.timer.TimerFormat
import com.ronald.syncclock.shared.timer.TimerMath
import kotlinx.coroutines.delay

private val presetsMinutes = listOf(1, 3, 5, 10)

@Composable
fun WearApp(
    alarms: List<Alarm>,
    timers: List<ClockTimer>,
    listenerEnabled: Boolean,
    dndFilter: Int,
    bedtimeOn: Boolean,
    canControlBedtime: Boolean,
    onStartTimer: (Long) -> Unit,
    onToggleTimer: (ClockTimer) -> Unit,
    onAddMinute: (String) -> Unit,
    onRemoveTimer: (String) -> Unit,
) {
    val listState = rememberScalingLazyListState()
    val now = rememberNow()
    MaterialTheme {
        Scaffold(
            timeText = { TimeText() },
            positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
        ) {
            ScalingLazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
                // Timers first: they're what you act on from the wrist.
                item { ListHeader { Text("타이머") } }
                // Each timer is followed by its own action row.
                timers.forEach { timer ->
                    item(key = timer.id) { TimerChip(timer, now, onToggle = { onToggleTimer(timer) }) }
                    if (timer.status != TimerStatus.RINGING) {
                        item(key = "actions-${timer.id}") {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CompactChip(onClick = { onAddMinute(timer.id) }, label = { Text("+1분") })
                                CompactChip(
                                    onClick = { onRemoveTimer(timer.id) },
                                    label = { Text("삭제") },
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
                                onClick = { onStartTimer(m * 60_000L) },
                                label = { Text("${m}분") },
                                colors = ChipDefaults.secondaryChipColors(),
                            )
                        }
                    }
                }

                item { ListHeader { Text("알람") } }
                if (alarms.isEmpty()) {
                    item { Text("폰에서 알람을 추가하세요", style = MaterialTheme.typography.caption1) }
                }
                items(alarms, key = { it.id }) { alarm -> AlarmChip(alarm) }

                item { ListHeader { Text("방해금지 · 취침 모드") } }
                item {
                    Text(
                        "방해금지: ${dndLabel(dndFilter)}\n취침 모드: ${if (bedtimeOn) "켜짐" else "꺼짐"}\n" +
                            (if (listenerEnabled) "✅ 방해금지 동기화 켜짐" else "방해금지 권한 필요 (README)") + "\n" +
                            (if (canControlBedtime) "✅ 취침 모드 연동 켜짐" else "취침 모드 권한 필요 (README)"),
                        style = MaterialTheme.typography.caption1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerChip(timer: ClockTimer, now: Long, onToggle: () -> Unit) {
    val ringing = timer.status == TimerStatus.RINGING
    Chip(
        onClick = onToggle,
        label = { Text(if (ringing) "시간 종료" else TimerFormat.clock(TimerMath.remaining(timer, now))) },
        secondaryLabel = {
            Text(
                when (timer.status) {
                    TimerStatus.RUNNING -> "탭하여 일시정지"
                    TimerStatus.PAUSED -> "일시정지됨 · 탭하여 계속"
                    TimerStatus.RINGING -> "탭하여 해제"
                },
            )
        },
        colors = if (timer.status == TimerStatus.PAUSED) ChipDefaults.secondaryChipColors() else ChipDefaults.primaryChipColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AlarmChip(alarm: Alarm) {
    Chip(
        onClick = {},
        enabled = alarm.enabled,
        label = { Text(AlarmFormat.time(alarm.hour, alarm.minute)) },
        secondaryLabel = {
            Text(listOf(AlarmFormat.repeat(alarm.repeatDays), alarm.label).filter { it.isNotBlank() }.joinToString(" · "))
        },
        colors = ChipDefaults.secondaryChipColors(),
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
