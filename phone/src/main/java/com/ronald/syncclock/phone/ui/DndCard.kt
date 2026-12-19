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
            Text("방해금지 · 수면 모드 동기화", style = MaterialTheme.typography.titleMedium)
            Text("현재 방해금지: ${dndLabel(status.dndFilter)}")
            Text(
                "수면 모드: " + when (status.sleepModeOn) {
                    true -> "켜짐"
                    false -> "꺼짐"
                    null -> "감지 불가"
                },
            )
            if (!status.listenerEnabled) {
                Text(
                    "알림 접근 권한이 필요합니다. 설정에서 SyncClock을 허용해 주세요. " +
                        "회색으로 막혀 있으면: 앱 정보 → ⋮ → '제한된 설정 허용' 후 다시 시도.",
                )
                Button(onClick = onOpenNotificationAccess) { Text("알림 접근 허용하기") }
                return@Column
            }
            Text("✅ 방해금지는 양쪽이 함께, 폰 수면 모드는 워치 취침 모드와 함께 바뀝니다.")
            if (!status.canControlSleepMode) {
                Text("워치에서 취침 모드를 켤 때 폰 수면 모드도 켜려면 '다른 앱 위에 표시' 권한이 필요합니다.")
                Button(onClick = onOpenOverlaySettings) { Text("다른 앱 위에 표시 허용하기") }
            }
            OutlinedButton(onClick = onSyncNow) { Text("지금 워치에 보내기") }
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

@Composable
fun BatteryCard(onRequest: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("배터리 사용 제한", style = MaterialTheme.typography.titleMedium)
            Text("배터리 최적화가 켜져 있으면 삼성이 앱을 절전 상태로 보내 알람과 동기화가 멈출 수 있습니다.")
            Button(onClick = onRequest) { Text("배터리 제한 해제") }
        }
    }
}
