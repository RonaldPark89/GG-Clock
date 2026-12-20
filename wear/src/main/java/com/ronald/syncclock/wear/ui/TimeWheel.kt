package com.ronald.syncclock.wear.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Text
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.core.Lang
import com.ronald.syncclock.shared.core.WheelMath
import com.ronald.syncclock.shared.core.WheelSlot
import com.ronald.syncclock.shared.model.Alarm

private fun two(n: Int) = n.toString().padStart(2, '0')

/**
 * The time wheel shared by Set timer and Set alarm (and, larger, by the phone):
 * a row of columns; tap one to select it, then turn the crown or swipe the
 * column up/down to change it.
 */
@Composable
fun TimeWheel(
    slots: List<WheelSlot>,
    focused: Int,
    onFocus: (Int) -> Unit,
    onStep: (index: Int, delta: Int) -> Unit,
    accent: Color,
    accentDim: Color,
    trailing: @Composable (() -> Unit)? = null,
) {
    val focusRequester = remember { FocusRequester() }
    val stepPx = with(LocalDensity.current) { 26.dp.toPx() }
    var rotary by remember { mutableFloatStateOf(0f) }
    val currentFocused by rememberUpdatedState(focused)
    val step by rememberUpdatedState(onStep)
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Row(
        modifier = Modifier
            .onRotaryScrollEvent { e ->
                rotary += e.verticalScrollPixels
                while (rotary >= stepPx) { step(currentFocused, 1); rotary -= stepPx }
                while (rotary <= -stepPx) { step(currentFocused, -1); rotary += stepPx }
                true
            }
            .focusRequester(focusRequester)
            .focusable(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        slots.forEachIndexed { i, slot ->
            if (i > 0) {
                Text(":", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Palette.faint,
                    modifier = Modifier.padding(horizontal = 1.dp).padding(bottom = 14.dp))
            }
            WheelColumn(slot, selected = i == focused, accent = accent, accentDim = accentDim,
                onTap = { onFocus(i) }, onDrag = { d -> onFocus(i); step(i, d) })
        }
        trailing?.invoke()
    }
}

@Composable
private fun WheelColumn(
    slot: WheelSlot,
    selected: Boolean,
    accent: Color,
    accentDim: Color,
    onTap: () -> Unit,
    onDrag: (Int) -> Unit,
) {
    val stepPx = with(LocalDensity.current) { 22.dp.toPx() }
    val drag by rememberUpdatedState(onDrag)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(50.dp)
            .pointerInput(Unit) {
                var acc = 0f
                detectVerticalDragGestures(onDragStart = { acc = 0f }) { change, dy ->
                    change.consume()
                    acc += dy
                    // Swiping up shows the next (larger) value.
                    while (acc <= -stepPx) { drag(1); acc += stepPx }
                    while (acc >= stepPx) { drag(-1); acc -= stepPx }
                }
            }
            .clickable(onClick = onTap),
    ) {
        Text(two(WheelMath.step(slot.value, -1, slot.range)), fontSize = 12.sp, color = Color(0xFF6E7A74))
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) accentDim else Color.Transparent)
                .then(if (selected) Modifier.border(BorderStroke(1.5.dp, accent), RoundedCornerShape(14.dp)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(two(slot.value), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = if (selected) accent else Color.White)
        }
        Text(two(WheelMath.step(slot.value, 1, slot.range)), fontSize = 12.sp, color = Color(0xFF6E7A74))
        Text(slot.label, fontSize = 10.sp, color = Palette.faint)
    }
}

@Composable
private fun QuickChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFF0E1A15))
            .border(BorderStroke(1.5.dp, Palette.timerDim), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) { Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Palette.timer, maxLines = 1) }
}

/** Set timer: hours · minutes · seconds, quick add, Start. */
@Composable
fun SetTimerScreen(onStart: (Long) -> Unit) {
    var total by rememberSaveable { mutableLongStateOf(5 * 60L) }
    var focused by rememberSaveable { mutableIntStateOf(1) }
    val (h, m, s) = WheelMath.hms(total)
    val slots = listOf(
        WheelSlot(h, 0..23, stringResource(R.string.unit_hr)),
        WheelSlot(m, 0..59, stringResource(R.string.unit_min)),
        WheelSlot(s, 0..59, stringResource(R.string.unit_sec)),
    )
    Box(Modifier.fillMaxSize()) {
        TopCurvedLabel(stringResource(R.string.set_timer))
        Column(
            // Below the curved title.
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TimeWheel(
                slots = slots,
                focused = focused,
                onFocus = { focused = it },
                onStep = { i, d ->
                    val v = slots.mapIndexed { k, sl -> if (k == i) WheelMath.step(sl.value, d, sl.range) else sl.value }
                    total = WheelMath.seconds(v[0], v[1], v[2])
                },
                accent = Palette.timer,
                accentDim = Palette.timerDim,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(1, 5, 10).forEach { n ->
                    QuickChip(stringResource(R.string.plus_minutes, n)) {
                        total = WheelMath.seconds(23, 59, 59).coerceAtMost(total + n * 60L)
                    }
                }
            }
        }
        EdgeButton(
            onClick = { if (total > 0) onStart(total * 1000) },
            modifier = Modifier.align(Alignment.BottomCenter),
            buttonSize = EdgeButtonSize.Small,
            enabled = total > 0,
            colors = ButtonDefaults.buttonColors(containerColor = Palette.timer, contentColor = Palette.onTimer),
        ) {
            SymbolIcon(Symbols.Play, tint = Palette.onTimer, size = 18.dp)
            Text(stringResource(R.string.start), fontWeight = FontWeight.Bold)
        }
    }
}

/** Set alarm: hour · minute with AM/PM and vibrate, repeat days, Save. */
@Composable
fun SetAlarmScreen(alarm: Alarm, isNew: Boolean, onChange: (Alarm) -> Unit, onSave: () -> Unit) {
    var focused by rememberSaveable { mutableIntStateOf(0) }
    val (h12, pm) = WheelMath.to12h(alarm.hour)
    val ko = Lang.isKorean()
    val slots = listOf(
        WheelSlot(h12, 1..12, stringResource(R.string.unit_hr)),
        WheelSlot(alarm.minute, 0..59, stringResource(R.string.unit_min)),
    )
    Box(Modifier.fillMaxSize()) {
        TopCurvedLabel(stringResource(if (isNew) R.string.set_alarm else R.string.edit_alarm))
        Column(
            // Below the curved title.
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TimeWheel(
                slots = slots,
                focused = focused,
                onFocus = { focused = it },
                onStep = { i, d ->
                    onChange(
                        if (i == 0) alarm.copy(hour = WheelMath.to24h(WheelMath.step(h12, d, 1..12), pm))
                        else alarm.copy(minute = WheelMath.step(alarm.minute, d, 0..59)),
                    )
                },
                accent = Palette.alarm,
                accentDim = Palette.alarmDim,
                trailing = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                    ) {
                        listOf(false to R.string.am, true to R.string.pm).forEach { (isPm, label) ->
                            val on = isPm == pm
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (on) Palette.alarm else Color.Transparent)
                                    .clickable { onChange(alarm.copy(hour = WheelMath.to24h(h12, isPm))) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(stringResource(label), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    color = if (on) Palette.onAlarm else Palette.faint)
                            }
                        }
                        RoundButton(
                            onClick = { onChange(alarm.copy(vibrate = !alarm.vibrate)) },
                            size = 26.dp,
                            background = if (alarm.vibrate) Palette.alarmDim else Palette.surface,
                        ) {
                            SymbolIcon(Symbols.Vibrate, tint = if (alarm.vibrate) Palette.alarm else Palette.faint, size = 14.dp,
                                contentDescription = stringResource(R.string.vibrate))
                        }
                    }
                },
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (1..7).forEach { day ->
                    val on = day in alarm.repeatDays
                    Box(
                        modifier = Modifier
                            .size(22.dp)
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
                            fontSize = 9.5.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                on -> Palette.onAlarm
                                day >= 6 -> Palette.warn
                                else -> Palette.muted
                            },
                        )
                    }
                }
            }
        }
        EdgeButton(
            onClick = onSave,
            modifier = Modifier.align(Alignment.BottomCenter),
            buttonSize = EdgeButtonSize.Small,
            colors = ButtonDefaults.buttonColors(containerColor = Palette.alarm, contentColor = Palette.onAlarm),
        ) {
            SymbolIcon(Symbols.Check, tint = Palette.onAlarm, size = 18.dp)
            Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
        }
    }
}
