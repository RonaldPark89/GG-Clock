package com.ronald.syncclock.phone.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.core.Lang
import com.ronald.syncclock.shared.core.WheelMath
import com.ronald.syncclock.shared.core.WheelSlot

private fun two(n: Int) = n.toString().padStart(2, '0')

/**
 * The time wheel, as on the watch but larger: tap a column to select it,
 * swipe a column up or down to change it.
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
    val step by rememberUpdatedState(onStep)
    Row(verticalAlignment = Alignment.CenterVertically) {
        slots.forEachIndexed { i, slot ->
            if (i > 0) {
                Text(":", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Palette.faint,
                    modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 22.dp))
            }
            WheelColumn(slot, i == focused, accent, accentDim, onTap = { onFocus(i) }, onDrag = { d -> onFocus(i); step(i, d) })
        }
        trailing?.invoke()
    }
}

@Composable
private fun WheelColumn(slot: WheelSlot, selected: Boolean, accent: Color, accentDim: Color, onTap: () -> Unit, onDrag: (Int) -> Unit) {
    val stepPx = with(LocalDensity.current) { 30.dp.toPx() }
    val drag by rememberUpdatedState(onDrag)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(78.dp)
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
        Text(two(WheelMath.step(slot.value, -1, slot.range)), fontSize = 19.sp, color = Palette.wheelFaint)
        Box(
            modifier = Modifier
                .size(width = 78.dp, height = 64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (selected) accentDim else Color.Transparent)
                .then(if (selected) Modifier.border(BorderStroke(2.dp, accent), RoundedCornerShape(22.dp)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(two(slot.value), fontSize = 50.sp, fontWeight = FontWeight.Bold, color = if (selected) accent else Color.White)
        }
        Text(two(WheelMath.step(slot.value, 1, slot.range)), fontSize = 19.sp, color = Palette.wheelFaint)
        Text(slot.label, fontSize = 13.sp, color = Palette.faint)
    }
}

@Composable
fun QuickChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0E1A15))
            .border(BorderStroke(1.5.dp, Palette.timerDim), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Palette.timer, maxLines = 1) }
}

/** Monday..Sunday as toggle circles, weekend in a warm color. */
@Composable
fun DayRow(days: Set<Int>, onChange: (Set<Int>) -> Unit) {
    val ko = Lang.isKorean()
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        (1..7).forEach { day ->
            val on = day in days
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (on) Palette.alarm else Color.Transparent)
                    .border(BorderStroke(1.5.dp, if (on) Palette.alarm else Palette.outline), CircleShape)
                    .clickable { onChange(if (on) days - day else days + day) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    AlarmFormat.dayName(day, ko).take(if (ko) 1 else 2),
                    fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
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
