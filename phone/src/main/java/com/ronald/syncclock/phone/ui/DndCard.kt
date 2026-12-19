package com.ronald.syncclock.phone.ui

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
import com.ronald.syncclock.shared.dnd.dndLabel

@Composable
fun DndCard(
    listenerEnabled: Boolean,
    dndFilter: Int,
    onOpenNotificationAccess: () -> Unit,
    onSyncNow: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("방해금지 동기화", style = MaterialTheme.typography.titleMedium)
            Text("현재 방해금지: ${dndLabel(dndFilter)}")
            if (listenerEnabled) {
                Text("✅ 동기화 켜짐 — 폰과 워치의 방해금지가 함께 바뀝니다.")
                OutlinedButton(onClick = onSyncNow) { Text("지금 워치에 보내기") }
            } else {
                Text(
                    "알림 접근 권한이 필요합니다. 설정에서 SyncClock을 허용해 주세요. " +
                        "회색으로 막혀 있으면: 앱 정보 → ⋮ → '제한된 설정 허용' 후 다시 시도.",
                )
                Button(onClick = onOpenNotificationAccess) { Text("알림 접근 허용하기") }
            }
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
            Text("잠금화면 알람 표시", style = MaterialTheme.typography.titleMedium)
            Text("알람이 울릴 때 잠금화면 위에 전체 화면으로 띄우려면 권한이 필요합니다.")
            Button(onClick = onOpenSettings) { Text("권한 허용하기") }
        }
    }
}
