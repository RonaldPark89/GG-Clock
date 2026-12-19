package com.ronald.syncclock.phone.ui

import com.ronald.syncclock.shared.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ronald.syncclock.shared.dnd.dndLabelRes

@Composable
fun DndCard(
    status: PhoneStatus,
    onOpenNotificationAccess: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.dnd_sleep_sync_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.dnd_status, stringResource(dndLabelRes(status.dndFilter))))
            Text(
                stringResource(
                    R.string.sleep_mode_status,
                    stringResource(
                        when (status.sleepModeOn) {
                            true -> R.string.state_on
                            false -> R.string.state_off
                            null -> R.string.state_undetectable
                        },
                    ),
                ),
            )
            if (!status.listenerEnabled) {
                Text(stringResource(R.string.notification_access_needed))
                Button(onClick = onOpenNotificationAccess) { Text(stringResource(R.string.allow_notification_access)) }
                return@Column
            }
            Text(stringResource(R.string.sync_on_summary))
            if (!status.canControlSleepMode) {
                Text(stringResource(R.string.overlay_needed))
                Button(onClick = onOpenOverlaySettings) { Text(stringResource(R.string.allow_overlay)) }
            }
            OutlinedButton(onClick = onSyncNow) { Text(stringResource(R.string.send_to_watch_now)) }
        }
    }
}

@Composable
fun FullScreenPermissionCard(onOpenSettings: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.fullscreen_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.fullscreen_body))
            Button(onClick = onOpenSettings) { Text(stringResource(R.string.allow_permission)) }
        }
    }
}

@Composable
fun BatteryCard(onRequest: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.battery_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.battery_body))
            Button(onClick = onRequest) { Text(stringResource(R.string.battery_button)) }
        }
    }
}
