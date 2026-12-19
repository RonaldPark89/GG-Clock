package com.ronald.syncclock.phone.ui

import com.ronald.syncclock.shared.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.model.Alarm
import java.time.Instant
import java.time.ZoneId

@Composable
fun AlarmListScreen(
    alarms: List<Alarm>,
    contentPadding: PaddingValues,
    onEdit: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    statusCards: @Composable () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (alarms.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.no_alarms),
                    modifier = Modifier.padding(vertical = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(alarms, key = { it.id }) { alarm ->
            AlarmRow(alarm, onClick = { onEdit(alarm) }, onToggle = { onToggle(alarm, it) })
        }
        item { statusCards() }
    }
}

@Composable
private fun AlarmRow(alarm: Alarm, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val dim = if (alarm.enabled) 1f else 0.45f
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    AlarmFormat.time(alarm.hour, alarm.minute),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = dim),
                )
                val details = listOf(AlarmFormat.repeat(alarm.repeatDays), alarm.label)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                Text(
                    details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = dim),
                )
                val snooze = alarm.snoozedUntil
                if (alarm.enabled && snooze != null && snooze > System.currentTimeMillis()) {
                    val t = Instant.ofEpochMilli(snooze).atZone(ZoneId.systemDefault())
                    Text(
                        stringResource(R.string.snoozed_until, AlarmFormat.time(t.hour, t.minute)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Switch(checked = alarm.enabled, onCheckedChange = onToggle)
        }
    }
}
