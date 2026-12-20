package com.ronald.syncclock.wear.ui

import android.app.NotificationManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.wear.compose.material3.Text
import com.ronald.syncclock.shared.R

/**
 * Status page: two big round toggles (DND and bedtime) that also switch the
 * phone. Problems with permissions show along the bottom edge only when present.
 */
@Composable
fun StatusPage(status: WatchStatus, actions: StatusActions) {
    val dndOn = status.dndFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
        status.dndFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    val warning = when {
        !status.listenerEnabled -> stringResource(R.string.dnd_permission_needed)
        !status.canControlBedtime -> stringResource(R.string.bedtime_permission_needed)
        !status.batteryUnrestricted -> stringResource(R.string.battery_optimized)
        else -> null
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        TopCurvedLabel(stringResource(R.string.synced_with_phone))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.offset(y = (-6).dp)) {
            ModeToggle(
                on = dndOn,
                icon = Symbols.Dnd,
                title = stringResource(R.string.dnd_short),
                state = stringResource(if (dndOn) R.string.state_on else R.string.state_off),
                onClick = actions.toggleDnd,
            )
            ModeToggle(
                on = status.bedtimeOn,
                icon = Symbols.Moon,
                title = stringResource(R.string.bedtime_short),
                state = stringResource(if (status.bedtimeOn) R.string.state_on else R.string.state_off),
                onClick = actions.toggleBedtime,
            )
        }
        if (warning != null) {
            BottomCurvedLabel(warning, color = Palette.warn, inset = 26.dp)
        } else {
            Text(
                stringResource(R.string.all_sync_ok),
                fontSize = 11.sp,
                color = Palette.faint,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-34).dp),
            )
        }
    }
}

@Composable
private fun ModeToggle(
    on: Boolean,
    icon: ImageVector,
    title: String,
    state: String,
    onClick: () -> Unit,
    size: Dp = 84.dp,
) {
    RoundButton(
        onClick = onClick,
        size = size,
        background = if (on) Palette.mode else Palette.surface,
        modifier = if (on) Modifier else Modifier.border(BorderStroke(2.dp, Palette.outline), CircleShape),
    ) {
        val fg = if (on) Palette.onMode else Color(0xFFD0D0D8)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SymbolIcon(icon, tint = fg, size = 24.dp)
            Text(title, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = fg, maxLines = 1)
            Text(state, fontSize = 10.sp, color = if (on) Palette.onMode else Palette.faint, maxLines = 1)
        }
    }
}
