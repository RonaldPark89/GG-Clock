package com.ronald.syncclock.phone.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.ronald.syncclock.shared.model.Alarm
import java.util.UUID

/** Phone UI state supplied by MainActivity. */
data class PhoneStatus(
    val listenerEnabled: Boolean,
    val dndFilter: Int,
    val fullScreenAllowed: Boolean,
)

@Composable
fun SyncClockApp(
    alarms: List<Alarm>,
    status: PhoneStatus,
    onSaveAlarm: (Alarm) -> Unit,
    onToggleAlarm: (Alarm, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onSyncDndNow: () -> Unit,
) {
    var editing by remember { mutableStateOf<Alarm?>(null) }

    val current = editing
    if (current != null) {
        AlarmEditScreen(
            initial = current,
            isNew = alarms.none { it.id == current.id },
            onSave = { onSaveAlarm(it); editing = null },
            onDelete = { onDeleteAlarm(current.id); editing = null },
            onCancel = { editing = null },
        )
        return
    }

    AlarmListScreen(
        alarms = alarms,
        onAdd = { editing = Alarm(id = UUID.randomUUID().toString(), hour = 7, minute = 0) },
        onEdit = { editing = it },
        onToggle = onToggleAlarm,
        statusCards = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!status.fullScreenAllowed) FullScreenPermissionCard(onOpenFullScreenSettings)
                DndCard(status.listenerEnabled, status.dndFilter, onOpenNotificationAccess, onSyncDndNow)
            }
        },
    )
}
