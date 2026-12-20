package com.ronald.syncclock.wear.ring

import com.ronald.syncclock.shared.R
import androidx.compose.ui.res.stringResource
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ronald.syncclock.shared.core.Lang
import com.ronald.syncclock.wear.ui.Palette
import com.ronald.syncclock.wear.ui.RoundButton
import com.ronald.syncclock.wear.ui.SymbolIcon
import com.ronald.syncclock.wear.ui.Symbols
import com.ronald.syncclock.wear.ui.splitClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.ronald.syncclock.shared.alarm.AlarmRules
import com.ronald.syncclock.shared.ring.RingService
import com.ronald.syncclock.shared.ring.RingState
import com.ronald.syncclock.shared.ring.Ringing
import kotlinx.coroutines.launch

/** Full-screen ringing UI on the watch. */
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RingState.current.collect { if (it == null) finish() }
            }
        }

        setContent {
            val ringing by RingState.current.collectAsState()
            MaterialTheme {
                RingScreen(
                    ringing = ringing,
                    onSecondary = {
                        startService(
                            if (ringing is Ringing.TimerRing) RingService.addMinuteIntent(this)
                            else RingService.snoozeIntent(this),
                        )
                    },
                    onDismiss = { startService(RingService.dismissIntent(this)) },
                )
            }
        }
    }
}

@Composable
private fun RingScreen(ringing: Ringing?, onSecondary: () -> Unit, onDismiss: () -> Unit) {
    val isTimer = ringing is Ringing.TimerRing
    val accent = if (isTimer) Palette.timer else Palette.alarm
    val dim = if (isTimer) Palette.timerDim else Palette.alarmDim
    val onAccent = if (isTimer) Palette.onTimer else Palette.onAlarm
    val secondary = if (isTimer) {
        stringResource(R.string.plus_one_minute)
    } else {
        stringResource(R.string.snooze_minutes, AlarmRules.SNOOZE_MINUTES)
    }
    val label = (ringing as? Ringing.AlarmRing)?.alarm?.label ?: (ringing as? Ringing.TimerRing)?.timer?.label

    // Rings that pulse outwards from the middle of the screen.
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2
            listOf(0f, 0.5f).forEach { phase ->
                val p = (pulse + phase) % 1f
                drawCircle(
                    color = accent.copy(alpha = 0.35f * (1f - p)),
                    radius = maxR * (0.45f + 0.55f * p),
                    style = Stroke(width = 10.dp.toPx() * (1f - p) + 2f),
                )
            }
        }
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!label.isNullOrBlank()) Text(label, fontSize = 13.sp, color = Palette.muted, maxLines = 1)
            when (ringing) {
                is Ringing.AlarmRing -> {
                    val (period, clock) = splitClock(ringing.alarm.hour, ringing.alarm.minute, Lang.isKorean())
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(period, fontSize = 13.sp, color = accent, modifier = Modifier.padding(end = 3.dp, bottom = 8.dp))
                        Text(clock, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                    }
                }
                is Ringing.TimerRing -> Text(
                    stringResource(R.string.timer_done),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp),
                )
                null -> Unit
            }
        }
        Row(
            modifier = Modifier.offset(y = 46.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundButton(onClick = onSecondary, size = 52.dp, background = dim) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!isTimer) SymbolIcon(Symbols.Snooze, tint = accent, size = 16.dp)
                    Text(secondary, fontSize = 9.sp, color = accent, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
            RoundButton(onClick = onDismiss, size = 68.dp, background = accent) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SymbolIcon(Symbols.Close, tint = onAccent, size = 22.dp)
                    Text(stringResource(R.string.dismiss), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = onAccent)
                }
            }
        }
    }
}
