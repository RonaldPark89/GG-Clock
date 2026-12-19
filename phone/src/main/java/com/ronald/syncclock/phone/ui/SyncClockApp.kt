package com.ronald.syncclock.phone.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ronald.syncclock.shared.dnd.dndLabel

@Composable
fun SyncClockApp(
    listenerEnabled: Boolean,
    dndFilter: Int,
    onOpenNotificationAccess: () -> Unit,
    onSyncNow: () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors) {
        Scaffold { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("SyncClock", style = MaterialTheme.typography.headlineMedium)
                DndCard(listenerEnabled, dndFilter, onOpenNotificationAccess, onSyncNow)
            }
        }
    }
}

@Composable
private fun DndCard(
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
