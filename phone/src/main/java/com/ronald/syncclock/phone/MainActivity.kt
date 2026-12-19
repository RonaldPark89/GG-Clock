package com.ronald.syncclock.phone

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.ronald.syncclock.phone.ui.SyncClockApp
import com.ronald.syncclock.shared.dnd.DndSync
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var listenerEnabled by mutableStateOf(false)
    private var dndFilter by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SyncClockApp(
                listenerEnabled = listenerEnabled,
                dndFilter = dndFilter,
                onOpenNotificationAccess = ::openNotificationAccess,
                onSyncNow = ::syncNow,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        listenerEnabled = DndSync.isListenerEnabled(this)
        dndFilter = DndSync.currentFilter(this)
    }

    private fun openNotificationAccess() {
        val component = DndSync.listenerComponent(this).flattenToString()
        val detail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
        } else null
        try {
            startActivity(detail ?: Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun syncNow() {
        dndFilter = DndSync.currentFilter(this)
        lifecycleScope.launch { DndSync.onLocalChange(applicationContext, dndFilter, force = true) }
    }
}
