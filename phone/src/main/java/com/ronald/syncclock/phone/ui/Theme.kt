package com.ronald.syncclock.phone.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Same colors as the watch (wear/.../ui/Round.kt): one accent per feature. */
object Palette {
    val timer = Color(0xFF5FBF92)
    val timerDim = Color(0xFF16352A)
    val onTimer = Color(0xFF0B1A12)
    val alarm = Color(0xFF9EE6C4)
    val alarmDim = Color(0xFF163A30)
    val onAlarm = Color(0xFF0B1A12)
    val mode = Color(0xFFC3CEC8)
    val modeDim = Color(0xFF2A3330)
    val onMode = Color(0xFF15201B)
    val background = Color(0xFF0A0F0D)
    val navBar = Color(0xFF111815)
    val surface = Color(0xFF18201D)
    val outline = Color(0xFF33403A)
    val muted = Color(0xFFBDC7C2)
    val faint = Color(0xFF8A9690)
    val warn = Color(0xFFF2B8A6)
    val wheelFaint = Color(0xFF6E7A74)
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
