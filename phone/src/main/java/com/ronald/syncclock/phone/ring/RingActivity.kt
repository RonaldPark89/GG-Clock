package com.ronald.syncclock.phone.ring

import com.ronald.syncclock.shared.R
import androidx.compose.ui.res.stringResource
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ronald.syncclock.phone.ui.SyncClockTheme
import com.ronald.syncclock.shared.alarm.AlarmFormat
import com.ronald.syncclock.shared.alarm.AlarmRules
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
    val (title, subtitle, secondaryLabel) = when (ringing) {
        is Ringing.AlarmRing -> Triple(
            AlarmFormat.time(ringing.alarm.hour, ringing.alarm.minute),
            ringing.alarm.label,
            stringResource(R.string.snooze_minutes, AlarmRules.SNOOZE_MINUTES),
        )
        is Ringing.TimerRing -> Triple(
            stringResource(R.string.timer_done),
            ringing.timer.label.ifBlank { TimerFormat.duration(ringing.timer.durationMs) },
            stringResource(R.string.plus_one_minute),
        )
        null -> Triple("", "", "")
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(title, style = MaterialTheme.typography.displayLarge)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(subtitle, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(64.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = onSecondary, modifier = Modifier.size(width = 140.dp, height = 64.dp)) {
                    Text(secondaryLabel)
                }
                Button(onClick = onDismiss, modifier = Modifier.size(width = 140.dp, height = 64.dp)) {
                    Text(stringResource(R.string.dismiss))
                }
            }
        }
    }
}
