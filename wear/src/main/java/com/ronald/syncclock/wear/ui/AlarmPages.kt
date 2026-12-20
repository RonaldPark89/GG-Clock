package com.ronald.syncclock.wear.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.alarm.AlarmTime
import com.ronald.syncclock.shared.core.Lang
import com.ronald.syncclock.shared.model.Alarm

/**
 * Alarm page: the next alarm large in the middle with a bezel ring showing how
 * close it is (a full ring = 24 hours away), then the rest as a list that
 * shrinks and curves away at the screen's edges.
 */
@Composable
fun AlarmPage(
    alarms: List<Alarm>,
    onAdd: () -> Unit,
    onEdit: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    onDelete: (Alarm) -> Unit,
) {
    val now = rememberNow(30_000L)
    val next = alarms
        .filter { it.enabled }
        .mapNotNull { a -> AlarmTime.nextTrigger(a)?.let { a to it.toInstant().toEpochMilli() } }
        .minByOrNull { it.second }
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val ko = Lang.isKorean()

    Box(Modifier.fillMaxSize()) {
        val untilFraction = next?.let { 1f - ((it.second - now) / 86_400_000f) } ?: 0f
        BezelRing(progress = untilFraction, color = Palette.alarm, track = Palette.alarmDim, width = 5.dp)
        ScreenScaffold(
            scrollState = listState,
            edgeButton = {
                EdgeButton(
                    onClick = onAdd,
                    buttonSize = EdgeButtonSize.Small,
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.alarm, contentColor = Palette.onAlarm),
                ) {
                    SymbolIcon(Symbols.Add, tint = Palette.onAlarm, size = 20.dp, contentDescription = stringResource(R.string.add_alarm))
                }
            },
        ) { contentPadding ->
            TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
                item(key = "next") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .padding(top = 8.dp, bottom = 6.dp)
                            .let { m -> next?.let { (a, _) -> m.clickable { onEdit(a) } } ?: m },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stringResource(R.string.next_alarm), fontSize = 12.sp, color = Palette.muted)
                        if (next != null) {
                            val (alarm, at) = next
                            val (period, clock) = splitClock(alarm.hour, alarm.minute, ko)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(period, fontSize = 14.sp, color = Palette.alarm, modifier = Modifier.padding(end = 4.dp, bottom = 8.dp))
                                Text(clock, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Palette.alarm)
                            }
                            Text(
                                AlarmFormat.untilRing(now, at) + " · " + AlarmFormat.repeat(alarm.repeatDays),
                                fontSize = 12.sp,
                                color = Palette.muted,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        } else {
                            Text(
                                stringResource(if (alarms.isEmpty()) R.string.no_alarms_short else R.string.alarms_off),
                                fontSize = 20.sp,
                                color = Palette.muted,
                                modifier = Modifier.padding(vertical = 14.dp),
                            )
                        }
                    }
                }
                items(alarms, key = { it.id }) { alarm ->
                    AlarmRow(
                        alarm = alarm,
                        onEdit = { onEdit(alarm) },
                        onToggle = { onToggle(alarm, it) },
                        onDelete = { onDelete(alarm) },
                        modifier = Modifier.transformedHeight(this, spec),
                    )
                }
                if (alarms.isNotEmpty()) {
                    item(key = "hint") {
                        Text(
                            stringResource(R.string.hold_to_delete_alarm),
                            fontSize = 10.sp,
                            color = Palette.faint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One alarm: tap to edit, hold to delete, switch on the right. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlarmRow(
    alarm: Alarm,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dim = if (alarm.enabled) 1f else 0.6f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Palette.surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .combinedClickable(onClick = onEdit, onLongClick = onDelete)
                .padding(start = 18.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        ) {
            Text(AlarmFormat.time(alarm.hour, alarm.minute), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = dim))
            Text(
                listOf(AlarmFormat.repeat(alarm.repeatDays), alarm.label).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 11.sp, color = Palette.muted.copy(alpha = dim), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .padding(end = 10.dp)
                .size(width = 40.dp, height = 24.dp)
                .clip(CircleShape)
                .background(if (alarm.enabled) Palette.alarmDim else Color(0xFF2C3632))
                .clickable { onToggle(!alarm.enabled) },
            contentAlignment = if (alarm.enabled) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (alarm.enabled) Palette.alarm else Color(0xFF6A7570)),
            )
        }
    }
}
