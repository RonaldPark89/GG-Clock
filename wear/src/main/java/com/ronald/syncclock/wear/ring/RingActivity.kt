package com.ronald.syncclock.wear.ring

import com.ronald.syncclock.shared.R
import androidx.compose.ui.res.stringResource
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.ronald.syncclock.shared.alarm.AlarmFormat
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
    val title = when (ringing) {
        is Ringing.AlarmRing -> AlarmFormat.time(ringing.alarm.hour, ringing.alarm.minute)
        is Ringing.TimerRing -> stringResource(R.string.timer_done)
        null -> ""
    }
    val secondary = if (ringing is Ringing.TimerRing) {
        stringResource(R.string.plus_one_minute)
    } else {
        stringResource(R.string.snooze_minutes, AlarmRules.SNOOZE_MINUTES)
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Text(title, style = MaterialTheme.typography.title1, textAlign = TextAlign.Center)
        val label = (ringing as? Ringing.AlarmRing)?.alarm?.label ?: (ringing as? Ringing.TimerRing)?.timer?.label
        if (!label.isNullOrBlank()) Text(label, style = MaterialTheme.typography.body2)
        Chip(
            onClick = onDismiss,
            label = { Text(stringResource(R.string.dismiss)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Chip(
            onClick = onSecondary,
            label = { Text(secondary) },
            colors = ChipDefaults.secondaryChipColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
