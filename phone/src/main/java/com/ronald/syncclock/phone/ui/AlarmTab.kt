package com.ronald.syncclock.phone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.alarm.AlarmTime
import com.ronald.syncclock.shared.core.WheelMath
import com.ronald.syncclock.shared.model.Alarm

@Composable
fun AlarmTab(alarms: List<Alarm>, onEdit: (Alarm) -> Unit, onToggle: (Alarm, Boolean) -> Unit, contentPadding: PaddingValues) {
    val now = rememberNow(30_000L)
    val next = alarms
        .filter { it.enabled }
        .mapNotNull { a -> AlarmTime.nextTrigger(a)?.let { a to it.toInstant().toEpochMilli() } }
        .minByOrNull { it.second }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "next") {
            Box(Modifier.padding(vertical = 8.dp).size(230.dp), contentAlignment = Alignment.Center) {
                // A full ring means the next alarm is 24 hours away.
                val untilFraction = next?.let { 1f - ((it.second - now) / 86_400_000f) } ?: 0f
                ProgressRing(untilFraction, Palette.alarm, Palette.alarmDim, 8.dp, Modifier.fillMaxSize())
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp)) {
                    Text(stringResource(R.string.next_alarm), fontSize = 13.sp, color = Palette.muted)
                    if (next != null) {
                        val (alarm, at) = next
                        val (h12, pm) = WheelMath.to12h(alarm.hour)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(stringResource(if (pm) R.string.pm else R.string.am), fontSize = 16.sp, color = Palette.alarm,
                                modifier = Modifier.padding(end = 4.dp, bottom = 12.dp))
                            Text("$h12:${alarm.minute.toString().padStart(2, '0')}", fontSize = 58.sp,
                                fontWeight = FontWeight.Bold, color = Palette.alarm)
                        }
                        Text(AlarmFormat.untilRing(now, at) + " · " + AlarmFormat.repeat(alarm.repeatDays),
                            fontSize = 12.5.sp, color = Palette.muted, textAlign = TextAlign.Center)
                    } else {
                        Text(stringResource(if (alarms.isEmpty()) R.string.no_alarms_short else R.string.alarms_off),
                            fontSize = 22.sp, color = Palette.muted, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
        items(alarms, key = { it.id }) { alarm -> AlarmCard(alarm, { onEdit(alarm) }, { onToggle(alarm, it) }) }
    }
}

@Composable
private fun AlarmCard(alarm: Alarm, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val dim = if (alarm.enabled) 1f else 0.55f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(38.dp))
            .background(Palette.surface)
            .clickable(onClick = onClick)
            .padding(start = 26.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(AlarmFormat.time(alarm.hour, alarm.minute), fontSize = 24.sp, fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = dim))
            Text(
                listOf(AlarmFormat.repeat(alarm.repeatDays), alarm.label).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 13.sp, color = Palette.muted.copy(alpha = dim), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = alarm.enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Palette.alarm,
                checkedTrackColor = Palette.alarmDim,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color(0xFF6A7570),
                uncheckedTrackColor = Color(0xFF2C3632),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
