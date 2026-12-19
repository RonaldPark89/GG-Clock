package com.ronald.syncclock.phone.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ronald.syncclock.shared.model.ClockTimer
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.timer.TimerFormat
import com.ronald.syncclock.shared.timer.TimerMath

/** Callbacks for the timer tab. */
data class TimerActions(
    val start: (durationMs: Long) -> Unit,
    val pause: (String) -> Unit,
    val resume: (String) -> Unit,
    val addMinute: (String) -> Unit,
    val remove: (String) -> Unit,
)

private val presetsMinutes = listOf(1, 3, 5, 10, 15, 30)

@Composable
fun TimerScreen(timers: List<ClockTimer>, contentPadding: PaddingValues, actions: TimerActions) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { NewTimerCard(onStart = actions.start) }
        items(timers, key = { it.id }) { timer -> TimerCard(timer, actions) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewTimerCard(onStart: (Long) -> Unit) {
    var minutes by rememberSaveable { mutableStateOf("") }
    var seconds by rememberSaveable { mutableStateOf("") }
    val customMs = ((minutes.toLongOrNull() ?: 0) * 60 + (seconds.toLongOrNull() ?: 0)) * 1000

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("새 타이머", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presetsMinutes.forEach { m ->
                    AssistChip(onClick = { onStart(m * 60_000L) }, label = { Text("${m}분") })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { minutes = it.filter(Char::isDigit).take(3) },
                    label = { Text("분") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = seconds,
                    onValueChange = { seconds = it.filter(Char::isDigit).take(2) },
                    label = { Text("초") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onStart(customMs); minutes = ""; seconds = "" },
                    enabled = customMs > 0,
                ) { Text("시작") }
            }
        }
    }
}

@Composable
private fun TimerCard(timer: ClockTimer, actions: TimerActions) {
    val ringing = timer.status == TimerStatus.RINGING
    // Only a running timer needs to tick, and only this card redraws.
    val now = if (timer.status == TimerStatus.RUNNING) rememberNow() else System.currentTimeMillis()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (ringing) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        } else CardDefaults.cardColors(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                timer.label.ifBlank { TimerFormat.duration(timer.durationMs) + " 타이머" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (ringing) "시간 종료" else TimerFormat.clock(TimerMath.remaining(timer, now)),
                style = MaterialTheme.typography.displayMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (timer.status) {
                    TimerStatus.RUNNING -> Button(onClick = { actions.pause(timer.id) }) { Text("일시정지") }
                    TimerStatus.PAUSED -> Button(onClick = { actions.resume(timer.id) }) { Text("계속") }
                    TimerStatus.RINGING -> Button(onClick = { actions.remove(timer.id) }) { Text("해제") }
                }
                OutlinedButton(onClick = { actions.addMinute(timer.id) }) { Text("+1분") }
                if (!ringing) TextButton(onClick = { actions.remove(timer.id) }) { Text("삭제") }
            }
        }
    }
}
