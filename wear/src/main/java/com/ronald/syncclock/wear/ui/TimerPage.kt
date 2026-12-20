package com.ronald.syncclock.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimePicker
import androidx.wear.compose.material3.TimePickerType
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.model.ClockTimer
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.timer.TimerFormat
import com.ronald.syncclock.shared.timer.TimerMath
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.math.abs

private val presetsMinutes = listOf(1, 3, 5, 10)

/**
 * Timer page: one running timer per screen, newest first, then the preset
 * picker. Turning the crown (or swiping up/down) moves between them.
 */
@Composable
fun TimerPage(
    timers: List<ClockTimer>,
    actions: WatchTimerActions,
    isCurrentPage: Boolean,
    onCustom: () -> Unit,
) {
    val newestFirst = timers.asReversed()
    val pageCount = newestFirst.size + 1
    val pager = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    var rotaryAccum by remember { mutableFloatStateOf(0f) }

    // Jump to a timer as soon as it's started from the presets.
    var lastCount by remember { mutableIntStateOf(timers.size) }
    LaunchedEffect(timers.size) {
        if (timers.size > lastCount) pager.animateScrollToPage(0)
        lastCount = timers.size
    }
    LaunchedEffect(isCurrentPage) { if (isCurrentPage) runCatching { focus.requestFocus() } }

    Box(
        Modifier
            .fillMaxSize()
            .onRotaryScrollEvent { event ->
                rotaryAccum += event.verticalScrollPixels
                if (abs(rotaryAccum) > 60f) {
                    val target = (pager.currentPage + if (rotaryAccum > 0) 1 else -1).coerceIn(0, pageCount - 1)
                    rotaryAccum = 0f
                    scope.launch { pager.animateScrollToPage(target) }
                }
                true
            }
            .focusRequester(focus)
            .focusable(),
    ) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val timer = newestFirst.getOrNull(page)
            if (timer != null) {
                TimerFace(timer, position = page + 1, total = newestFirst.size, actions = actions)
            } else {
                PresetFace(onStart = { actions.start(it * 60_000L) }, onCustom = onCustom)
            }
        }
        if (pageCount > 1) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(pageCount) { i ->
                    val selected = i == pager.currentPage
                    Box(
                        Modifier
                            .size(if (selected) 6.dp else 4.dp)
                            .clip(CircleShape)
                            .background(if (selected) Palette.timer else Palette.outline),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimerFace(timer: ClockTimer, position: Int, total: Int, actions: WatchTimerActions) {
    val ringing = timer.status == TimerStatus.RINGING
    val now = if (timer.status == TimerStatus.RUNNING) rememberNow(250L) else System.currentTimeMillis()
    val remaining = TimerMath.remaining(timer, now)
    val progress = if (timer.durationMs > 0) remaining.toFloat() / timer.durationMs else 0f
    val paused = timer.status == TimerStatus.PAUSED

    Box(Modifier.fillMaxSize()) {
        BezelRing(
            progress = if (ringing) 1f else progress,
            color = if (paused) Palette.faint else Palette.timer,
            track = Palette.timerDim,
            width = 8.dp,
        )
        TopCurvedLabel(
            if (total > 1) stringResource(R.string.timer_position, position, total)
            else stringResource(R.string.timer_of, TimerFormat.duration(timer.durationMs)),
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 20.dp)
                .combinedClickable(
                    onClick = { actions.toggle(timer) },
                    onLongClick = { actions.remove(timer.id) },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (ringing) stringResource(R.string.time_up) else TimerFormat.clock(remaining),
                fontSize = if (ringing) 30.sp else 46.sp,
                fontWeight = FontWeight.Bold,
                color = if (paused) Palette.muted else androidx.compose.ui.graphics.Color.White,
            )
            Text(
                stringResource(
                    when (timer.status) {
                        TimerStatus.RUNNING -> R.string.hint_pause_hold_delete
                        TimerStatus.PAUSED -> R.string.hint_resume_hold_delete
                        TimerStatus.RINGING -> R.string.tap_to_dismiss
                    },
                ),
                fontSize = 12.sp,
                color = Palette.muted,
                textAlign = TextAlign.Center,
            )
        }
        if (!ringing) {
            EdgeButton(
                onClick = { actions.addMinute(timer.id) },
                modifier = Modifier.align(Alignment.BottomCenter),
                buttonSize = EdgeButtonSize.Small,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.timer, contentColor = Palette.onTimer),
            ) { Text(stringResource(R.string.plus_one_minute), fontWeight = FontWeight.Bold) }
        }
    }
}

/** Four presets on a circle, "custom" in the middle. */
@Composable
private fun PresetFace(onStart: (Int) -> Unit, onCustom: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        TopCurvedLabel(stringResource(R.string.new_timer))
        val offsets = listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)
        presetsMinutes.zip(offsets).forEach { (m, o) ->
            RoundButton(
                onClick = { onStart(m) },
                size = 50.dp,
                background = Palette.timerDim,
                modifier = Modifier.offset(x = (o.first * 44).dp, y = (o.second * 44).dp),
            ) {
                Text(stringResource(R.string.minutes_short, m), color = Palette.timer, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        RoundButton(onClick = onCustom, size = 60.dp, background = Palette.timer) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SymbolIcon(Symbols.Add, tint = Palette.onTimer, size = 18.dp)
                Text(stringResource(R.string.custom_timer), color = Palette.onTimer, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Hours, minutes and seconds, set with the crown. */
@Composable
fun CustomTimerPicker(onDone: (Long) -> Unit) {
    TimePicker(
        initialTime = LocalTime.of(0, 5, 0),
        onTimePicked = { t -> onDone(t.toSecondOfDay() * 1000L) },
        timePickerType = TimePickerType.HoursMinutesSeconds24H,
    )
}
