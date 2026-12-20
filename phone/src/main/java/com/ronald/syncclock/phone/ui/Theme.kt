package com.ronald.syncclock.phone.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Same colors as the watch (wear/.../ui/Round.kt): one accent per feature. */
object Palette {
    val timer = Color(0xFFFFB86B)
    val timerDim = Color(0xFF3A2A18)
    val onTimer = Color(0xFF241503)
    val alarm = Color(0xFF8AB4F8)
    val alarmDim = Color(0xFF1C2A44)
    val onAlarm = Color(0xFF0B1A33)
    val mode = Color(0xFFC3A6FF)
    val modeDim = Color(0xFF2A2140)
    val onMode = Color(0xFF1D0F3A)
    val background = Color(0xFF0E0E12)
    val navBar = Color(0xFF15151A)
    val surface = Color(0xFF1C1C22)
    val outline = Color(0xFF3A3A44)
    val muted = Color(0xFFBDBDC6)
    val faint = Color(0xFF8A8A95)
    val warn = Color(0xFFFF9E8A)
    val wheelFaint = Color(0xFF55555F)
}

/** Always dark, to match the watch. */
@Composable
fun SyncClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.alarm,
            onPrimary = Palette.onAlarm,
            background = Palette.background,
            surface = Palette.background,
            surfaceVariant = Palette.surface,
            surfaceContainer = Palette.navBar,
            onSurface = Color.White,
            onSurfaceVariant = Palette.muted,
            outline = Palette.outline,
            error = Palette.warn,
        ),
        content = content,
    )
}
