package com.ronald.syncclock.phone.ring

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ronald.syncclock.phone.ui.Palette
import com.ronald.syncclock.phone.ui.RoundButton
import com.ronald.syncclock.phone.ui.SymbolIcon
import com.ronald.syncclock.phone.ui.Symbols
import com.ronald.syncclock.phone.ui.SyncClockTheme
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.alarm.AlarmRules
import com.ronald.syncclock.shared.core.WheelMath
import com.ronald.syncclock.shared.ring.RingService
import com.ronald.syncclock.shared.ring.RingState
import com.ronald.syncclock.shared.ring.Ringing
import com.ronald.syncclock.shared.timer.TimerFormat
import kotlinx.coroutines.launch

/** Full-screen ringing UI for alarms and timers, shown over the lock screen. */
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Close once ringing stops: from here, the notification, or the watch.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RingState.current.collect { if (it == null) finish() }
            }
        }

        setContent {
            val ringing by RingState.current.collectAsState()
            SyncClockTheme {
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
    Box(Modifier.fillMaxSize().background(Palette.background)) {
        Box(Modifier.align(Alignment.Center).padding(bottom = 140.dp).size(340.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2
                drawCircle(accent.copy(alpha = 0.12f), radius = r - 8.dp.toPx(), style = Stroke(14.dp.toPx()))
                drawCircle(accent.copy(alpha = 0.22f), radius = r - 32.dp.toPx(), style = Stroke(14.dp.toPx()))
                drawCircle(dim, radius = r - 54.dp.toPx())
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                when (ringing) {
                    is Ringing.AlarmRing -> {
                        val alarm = ringing.alarm
                        val (h12, pm) = WheelMath.to12h(alarm.hour)
                        Text(alarm.label.ifBlank { stringResource(R.string.alarm) }, fontSize = 15.sp, color = Palette.muted)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(stringResource(if (pm) R.string.pm else R.string.am), fontSize = 18.sp, color = accent,
                                modifier = Modifier.padding(end = 5.dp, bottom = 14.dp))
                            Text("$h12:${alarm.minute.toString().padStart(2, '0')}", fontSize = 72.sp, fontWeight = FontWeight.Bold, color = accent)
                        }
                    }
                    is Ringing.TimerRing -> {
                        val timer = ringing.timer
                        Text(timer.label.ifBlank { TimerFormat.duration(timer.durationMs) }, fontSize = 15.sp, color = Palette.muted)
                        Text(stringResource(R.string.time_up), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                    null -> Unit
                }
                Text(stringResource(R.string.ringing_on_watch), fontSize = 13.sp, color = Palette.faint)
            }
        }
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 72.dp),
            horizontalArrangement = Arrangement.spacedBy(44.dp),
        ) {
            RoundButton(onClick = onSecondary, size = 96.dp, background = Palette.surface, outlined = true) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isTimer) {
                        Text(stringResource(R.string.plus_one_minute), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Palette.muted)
                    } else {
                        SymbolIcon(Symbols.Snooze, tint = Palette.muted, size = 30.dp)
                        Text(stringResource(R.string.snooze_minutes, AlarmRules.SNOOZE_MINUTES), fontSize = 12.sp, color = Palette.muted)
                    }
                }
            }
            RoundButton(onClick = onDismiss, size = 96.dp, background = accent) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SymbolIcon(Symbols.Check, tint = onAccent, size = 34.dp)
                    Text(stringResource(R.string.dismiss), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = onAccent)
                }
            }
        }
    }
}

