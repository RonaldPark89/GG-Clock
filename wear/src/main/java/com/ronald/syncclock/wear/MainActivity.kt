package com.ronald.syncclock.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ronald.syncclock.shared.dnd.DndSync
import com.ronald.syncclock.wear.ui.WearApp

class MainActivity : ComponentActivity() {
    private var listenerEnabled by mutableStateOf(false)
    private var dndFilter by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WearApp(listenerEnabled = listenerEnabled, dndFilter = dndFilter) }
    }

    override fun onResume() {
        super.onResume()
        listenerEnabled = DndSync.isListenerEnabled(this)
        dndFilter = DndSync.currentFilter(this)
    }
}
