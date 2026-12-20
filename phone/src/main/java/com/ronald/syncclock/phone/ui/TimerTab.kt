package com.ronald.syncclock.phone.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.model.ClockTimer
import com.ronald.syncclock.shared.model.TimerStatus
import com.ronald.syncclock.shared.timer.TimerFormat
import com.ronald.syncclock.shared.timer.TimerMath
import java.time.Instant
import java.time.ZoneId

/** Callbacks for the timer tab. */
data class TimerActions(
    val start: (durationMs: Long) -> Unit,
    val pause: (String) -> Unit,
    val resume: (String) -> Unit,
    val addMinute: (String) -> Unit,
    val remove: (String) -> Unit,
)

private val presetsMinutes = listOf(1, 3, 5, 10)

@Composable
fun TimerTab(timers: List<ClockTimer>, actions: TimerActions, onCustom: () -> Unit, contentPadding: PaddingValues) {
    // The ringing or newest timer gets the big ring; the rest are cards.
    val featured = timers.lastOrNull { it.status == TimerStatus.RINGING } ?: timers.lastOrNull()
    val others = timers.filter { it.id != featured?.id }.asReversed()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "featured") { FeaturedTimer(featured, actions) }
        item(key = "new") {
            Column(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.new_timer), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    color = Palette.muted, modifier = Modifier.padding(start = 8.dp, bottom = 10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    presetsMinutes.forEach { m ->
                        RoundButton(onClick = { actions.start(m * 60_000L) }, size = 58.dp, background = Palette.timerDim) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$m", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Palette.timer, lineHeight = 18.sp)
                                Text(stringResource(R.string.unit_min), fontSize = 10.sp, color = Palette.timer, lineHeight = 11.sp)
                            }
                        }
                    }
                    RoundButton(onClick = onCustom, size = 58.dp, background = Palette.timer) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SymbolIcon(Symbols.Add, tint = Palette.onTimer, size = 20.dp)
                            Text(stringResource(R.string.custom_timer), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                color = Palette.onTimer, lineHeight = 11.sp)
                        }
                    }
                }
            }
        }
        items(others, key = { it.id }) { TimerCard(it, actions) }
    }
}

@Composable
private fun FeaturedTimer(timer: ClockTimer?, actions: TimerActions) {
    val now = if (timer?.status == TimerStatus.RUNNING) rememberNow() else System.currentTimeMillis()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 8.dp)) {
        Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
            val progress = timer?.let { TimerMath.remaining(it, now).toFloat() / it.durationMs.coerceAtLeast(1) } ?: 0f
            ProgressRing(progress, Palette.timer, Palette.timerDim, 8.dp, Modifier.fillMaxSize())
            if (timer == null) {
                Text(stringResource(R.string.no_timers), fontSize = 15.sp, color = Palette.faint)
            } else {
                val ringing = timer.status == TimerStatus.RINGING
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(timerTitle(timer), fontSize = 13.sp, color = Palette.muted)
                    Text(
                        if (ringing) stringResource(R.string.time_up) else TimerFormat.clock(TimerMath.remaining(timer, now)),
                        fontSize = if (ringing) 40.sp else 62.sp, fontWeight = FontWeight.Bold,
                        color = if (ringing) Palette.timer else Color.White,
                    )
                    Text(
                        when (timer.status) {
                            TimerStatus.RUNNING -> stringResource(R.string.ends_at, clockAt(timer.endsAt ?: now))
                            TimerStatus.PAUSED -> stringResource(R.string.paused)
                            TimerStatus.RINGING -> ""
                        },
                        fontSize = 12.sp, color = Palette.faint,
                    )
                }
            }
        }
        if (timer != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RoundButton(onClick = { actions.remove(timer.id) }, size = 52.dp, background = Palette.surface, outlined = true) {
                    SymbolIcon(Symbols.Delete, tint = Palette.muted, contentDescription = stringResource(R.string.delete))
                }
                RoundButton(
                    onClick = {
                        when (timer.status) {
                            TimerStatus.RUNNING -> actions.pause(timer.id)
                            TimerStatus.PAUSED -> actions.resume(timer.id)
                            TimerStatus.RINGING -> actions.remove(timer.id)
                        }
                    },
                    size = 68.dp,
                    background = Palette.timer,
                ) {
                    when (timer.status) {
                        TimerStatus.RUNNING -> SymbolIcon(Symbols.Pause, Palette.onTimer, 30.dp, stringResource(R.string.pause))
                        TimerStatus.PAUSED -> SymbolIcon(Symbols.Play, Palette.onTimer, 30.dp, stringResource(R.string.resume))
                        TimerStatus.RINGING -> SymbolIcon(Symbols.Check, Palette.onTimer, 30.dp, stringResource(R.string.dismiss))
                    }
                }
                RoundButton(onClick = { actions.addMinute(timer.id) }, size = 52.dp, background = Palette.timerDim) {
                    Text(stringResource(R.string.plus_one_minute), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Palette.timer)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimerCard(timer: ClockTimer, actions: TimerActions) {
    val now = if (timer.status == TimerStatus.RUNNING) rememberNow() else System.currentTimeMillis()
    val toggle = {
        when (timer.status) {
            TimerStatus.RUNNING -> actions.pause(timer.id)
            TimerStatus.PAUSED -> actions.resume(timer.id)
            TimerStatus.RINGING -> actions.remove(timer.id)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(31.dp))
            .background(Palette.surface)
            .combinedClickable(onClick = toggle, onLongClick = { actions.remove(timer.id) })
            .padding(start = 22.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (timer.status == TimerStatus.PAUSED) Palette.outline else Palette.timer))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                if (timer.status == TimerStatus.RINGING) stringResource(R.string.time_up) else TimerFormat.clock(TimerMath.remaining(timer, now)),
                fontSize = 18.sp, fontWeight = FontWeight.Bold,
            )
            Text(timerTitle(timer), fontSize = 12.sp, color = Palette.muted)
        }
        SymbolIcon(
            when (timer.status) {
                TimerStatus.RUNNING -> Symbols.Pause
                TimerStatus.PAUSED -> Symbols.Play
                TimerStatus.RINGING -> Symbols.Check
            },
            tint = Palette.timer,
        )
    }
}

@Composable
private fun timerTitle(timer: ClockTimer): String =
    timer.label.ifBlank { stringResource(R.string.timer_label_fallback, TimerFormat.duration(timer.durationMs)) }

private fun clockAt(ms: Long): String {
    val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    return AlarmFormat.time(t.hour, t.minute)
}
