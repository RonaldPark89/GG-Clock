package com.ronald.syncclock.wear.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.wear.compose.material3.SplitSwitchButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimePicker
import androidx.wear.compose.material3.TimePickerType
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.alarm.AlarmTime
import com.ronald.syncclock.shared.core.Lang
import com.ronald.syncclock.shared.model.Alarm
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin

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
                    SplitSwitchButton(
                        checked = alarm.enabled,
                        onCheckedChange = { onToggle(alarm, it) },
                        toggleContentDescription = AlarmFormat.time(alarm.hour, alarm.minute),
                        onContainerClick = { onEdit(alarm) },
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        label = {
                            Text(AlarmFormat.time(alarm.hour, alarm.minute), fontWeight = FontWeight.Bold)
                        },
                        secondaryLabel = {
                            Text(
                                listOf(AlarmFormat.repeat(alarm.repeatDays), alarm.label).filter { it.isNotBlank() }.joinToString(" · "),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
    }
}

/**
 * Edit an alarm on one round screen: time at the top, vibrate/delete, a save
 * button in the middle and the seven weekdays along the bottom arc.
 */
@Composable
fun AlarmEditScreen(
    alarm: Alarm,
    isNew: Boolean,
    onChange: (Alarm) -> Unit,
    onPickTime: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    val ko = Lang.isKorean()
    val (period, clock) = splitClock(alarm.hour, alarm.minute, ko)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val radius = maxWidth / 2
        TopCurvedLabel(stringResource(if (isNew) R.string.add_alarm else R.string.edit_alarm))

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 38.dp)
                .clip(CircleShape)
                .clickable(onClick = onPickTime)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(period, fontSize = 12.sp, color = Palette.alarm, modifier = Modifier.padding(end = 3.dp, bottom = 6.dp))
            Text(clock, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Palette.alarm)
        }

        // Vibrate · save · delete across the middle.
        Row(
            modifier = Modifier.offset(y = radius * 0.08f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundButton(
                onClick = { onChange(alarm.copy(vibrate = !alarm.vibrate)) },
                size = 32.dp,
                background = if (alarm.vibrate) Palette.alarmDim else Palette.surface,
            ) {
                SymbolIcon(
                    Symbols.Vibrate,
                    tint = if (alarm.vibrate) Palette.alarm else Palette.faint,
                    size = 16.dp,
                    contentDescription = stringResource(R.string.vibrate),
                )
            }
            RoundButton(onClick = onSave, size = 42.dp, background = Palette.alarm) {
                SymbolIcon(Symbols.Check, tint = Palette.onAlarm, size = 22.dp, contentDescription = stringResource(R.string.save))
            }
            if (isNew) {
                Box(Modifier.size(32.dp))
            } else {
                RoundButton(onClick = onDelete, size = 32.dp, background = Palette.surface) {
                    SymbolIcon(Symbols.Delete, tint = Palette.muted, size = 16.dp, contentDescription = stringResource(R.string.delete))
                }
            }
        }

        // Monday on the left, Sunday on the right, along the lower arc.
        val dayRadius = radius * 0.78f
        (1..7).forEach { day ->
            val angle = Math.toRadians(165.0 - (day - 1) * 25.0)
            val on = day in alarm.repeatDays
            val weekend = day >= 6
            Box(
                modifier = Modifier
                    .offset(x = dayRadius * cos(angle).toFloat(), y = dayRadius * sin(angle).toFloat())
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (on) Palette.alarm else Color.Transparent)
                    .border(BorderStroke(1.5.dp, if (on) Palette.alarm else Palette.outline), CircleShape)
                    .clickable {
                        onChange(alarm.copy(repeatDays = if (on) alarm.repeatDays - day else alarm.repeatDays + day))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    AlarmFormat.dayName(day, ko).take(if (ko) 1 else 2),
                    fontSize = 11.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        on -> Palette.onAlarm
                        weekend -> Palette.warn
                        else -> Palette.muted
                    },
                )
            }
        }
    }
}

/** 24-hour time, set with the crown. */
@Composable
fun AlarmTimePicker(hour: Int, minute: Int, onConfirm: (Int, Int) -> Unit) {
    TimePicker(
        initialTime = LocalTime.of(hour, minute),
        onTimePicked = { onConfirm(it.hour, it.minute) },
        timePickerType = TimePickerType.HoursMinutes24H,
    )
}
