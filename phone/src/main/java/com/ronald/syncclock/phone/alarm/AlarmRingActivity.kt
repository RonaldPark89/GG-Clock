package com.ronald.syncclock.phone.alarm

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
import com.ronald.syncclock.shared.model.Alarm
import kotlinx.coroutines.launch

/** Full-screen ringing UI, shown over the lock screen. */
class AlarmRingActivity : ComponentActivity() {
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

        // Close once the alarm stops, from here, the notification, or the watch.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AlarmRingService.ringing.collect { if (it == null) finish() }
            }
        }

        setContent {
            val alarm by AlarmRingService.ringing.collectAsState()
            SyncClockTheme {
                RingScreen(
                    alarm = alarm,
                    onSnooze = { startService(AlarmRingService.snoozeIntent(this)) },
                    onDismiss = { startService(AlarmRingService.dismissIntent(this)) },
                )
            }
        }
    }
}

@Composable
private fun RingScreen(alarm: Alarm?, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = alarm?.let { AlarmFormat.time(it.hour, it.minute) } ?: "",
                style = MaterialTheme.typography.displayLarge,
            )
            val label = alarm?.label.orEmpty()
            if (label.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(label, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(64.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = onSnooze, modifier = Modifier.size(width = 140.dp, height = 64.dp)) {
                    Text("스누즈 ${AlarmActions.SNOOZE_MINUTES}분")
                }
                Button(onClick = onDismiss, modifier = Modifier.size(width = 140.dp, height = 64.dp)) {
                    Text("해제")
                }
            }
        }
    }
}
