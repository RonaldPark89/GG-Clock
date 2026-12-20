package com.ronald.syncclock.phone.ui

import android.app.NotificationManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.dnd.dndLabelRes

/** Phone status shown on the DND tab, supplied by MainActivity. */
data class PhoneStatus(
    val listenerEnabled: Boolean,
    val dndFilter: Int,
    val fullScreenAllowed: Boolean,
    /** Phone sleep mode; null if it can't be detected on this device. */
    val sleepModeOn: Boolean?,
    /** Whether the app may start Samsung's sleep mode from the background. */
    val canControlSleepMode: Boolean,
    /** Exempt from battery optimization, so Samsung won't put the app to sleep. */
    val batteryUnrestricted: Boolean,
    /** Null until checked. */
    val watchConnected: Boolean? = null,
)

data class DndActions(
    val toggleDnd: () -> Unit,
    val toggleSleepMode: () -> Unit,
    val openNotificationAccess: () -> Unit,
    val openOverlaySettings: () -> Unit,
    val requestBatteryExemption: () -> Unit,
    val openFullScreenSettings: () -> Unit,
    val syncNow: () -> Unit,
    val openSponsor: () -> Unit,
)

@Composable
fun DndTab(status: PhoneStatus, actions: DndActions, contentPadding: PaddingValues) {
    val dndOn = status.dndFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
        status.dndFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (status.watchConnected == false) R.string.watch_not_connected else R.string.synced_with_watch),
            fontSize = 14.sp, color = if (status.watchConnected == false) Palette.warn else Palette.muted,
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            ModeToggle(
                on = dndOn,
                icon = Symbols.Dnd,
                title = stringResource(R.string.dnd_short),
                state = if (dndOn) stringResource(dndLabelRes(status.dndFilter)) else stringResource(R.string.state_off),
                onClick = actions.toggleDnd,
            )
            ModeToggle(
                on = status.sleepModeOn == true,
                icon = Symbols.Moon,
                title = stringResource(R.string.sleep_mode),
                state = stringResource(
                    when (status.sleepModeOn) {
                        true -> R.string.state_on
                        false -> R.string.state_off
                        null -> R.string.state_undetectable
                    },
                ),
                onClick = actions.toggleSleepMode,
                enabled = status.sleepModeOn != null,
            )
        }
        Text(stringResource(R.string.sleep_bedtime_link), fontSize = 12.5.sp, color = Palette.faint,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Palette.surface)
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            StatusRow(stringResource(R.string.row_notification_access), status.listenerEnabled,
                stringResource(R.string.status_allowed), actions.openNotificationAccess)
            HorizontalDivider(color = Color(0xFF1E2723))
            StatusRow(stringResource(R.string.row_overlay), status.canControlSleepMode,
                stringResource(R.string.status_allowed), actions.openOverlaySettings)
            HorizontalDivider(color = Color(0xFF1E2723))
            StatusRow(stringResource(R.string.row_battery), status.batteryUnrestricted,
                stringResource(R.string.status_unrestricted), actions.requestBatteryExemption)
            HorizontalDivider(color = Color(0xFF1E2723))
            StatusRow(stringResource(R.string.row_fullscreen), status.fullScreenAllowed,
                stringResource(R.string.status_allowed), actions.openFullScreenSettings)
            HorizontalDivider(color = Color(0xFF1E2723))
            StatusRow(
                stringResource(R.string.row_watch), status.watchConnected != false,
                stringResource(if (status.watchConnected == null) R.string.dnd_unknown else R.string.status_connected),
                onFix = null, notOkText = stringResource(R.string.status_not_connected),
            )
        }
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .border(BorderStroke(1.5.dp, Palette.mode), RoundedCornerShape(24.dp))
                .clickable(onClick = actions.syncNow)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SymbolIcon(Symbols.Watch, tint = Palette.mode, size = 18.dp)
            Text(stringResource(R.string.send_to_watch_now), color = Palette.mode, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(32.dp))
        SupportCard(actions.openSponsor)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ModeToggle(
    on: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    state: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    RoundButton(
        onClick = { if (enabled) onClick() },
        size = 136.dp,
        background = if (on) Palette.mode else Palette.surface,
        outlined = !on,
        modifier = Modifier.alpha(if (enabled) 1f else 0.5f),
    ) {
        val fg = if (on) Palette.onMode else Color(0xFFD6DDD9)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 10.dp)) {
            SymbolIcon(icon, tint = fg, size = 34.dp)
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
            Text(state, fontSize = 12.sp, color = if (on) Palette.onMode else Palette.faint, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, okText: String, onFix: (() -> Unit)?, notOkText: String? = null) {
    Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        when {
            ok -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(okText, fontSize = 13.sp, color = Palette.muted)
                SymbolIcon(Symbols.CheckCircle, tint = Palette.mode, size = 18.dp)
            }
            onFix != null -> Text(
                stringResource(R.string.status_allow), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Palette.onMode,
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Palette.mode).clickable(onClick = onFix)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
            else -> Text(notOkText.orEmpty(), fontSize = 13.sp, color = Palette.warn)
        }
    }
}

/** Link to GitHub Sponsors: the app is free, support is optional. */
@Composable
private fun SupportCard(onClick: () -> Unit) {
    val pink = Color(0xFFEA4AAA)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Palette.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SymbolIcon(Symbols.Heart, tint = pink, size = 26.dp)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.support_title), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.support_body), fontSize = 12.5.sp, color = Palette.muted)
        }
    }
}
