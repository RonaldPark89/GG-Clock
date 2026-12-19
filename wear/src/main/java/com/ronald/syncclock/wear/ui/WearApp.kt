package com.ronald.syncclock.wear.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.ronald.syncclock.shared.dnd.dndLabel

@Composable
fun WearApp(listenerEnabled: Boolean, dndFilter: Int) {
    MaterialTheme {
        Scaffold(timeText = { TimeText() }) {
            ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
                item { Text("SyncClock", style = MaterialTheme.typography.title2) }
                item { Text("방해금지: ${dndLabel(dndFilter)}", textAlign = TextAlign.Center) }
                item {
                    Text(
                        if (listenerEnabled) "✅ 동기화 켜짐"
                        else "권한 필요: PC에서 README의 adb 명령을 실행하세요",
                        style = MaterialTheme.typography.caption1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
