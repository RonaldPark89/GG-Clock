package com.ronald.syncclock.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.CurvedDirection
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.material3.CurvedTextDefaults
import androidx.wear.compose.material3.curvedText
import androidx.wear.compose.material3.Icon
import kotlinx.coroutines.delay

/** Accent colours: one per feature, so each page is recognisable at a glance. */
object Palette {
    val timer = Color(0xFFFFB86B)
    val timerDim = Color(0xFF3A2A18)
    val onTimer = Color(0xFF241503)
    val alarm = Color(0xFF8AB4F8)
    val alarmDim = Color(0xFF1C2A44)
    val onAlarm = Color(0xFF0B1A33)
    val mode = Color(0xFFC3A6FF)
    val onMode = Color(0xFF1D0F3A)
    val surface = Color(0xFF1C1C22)
    val outline = Color(0xFF3A3A44)
    val muted = Color(0xFFBDBDC6)
    val faint = Color(0xFF8A8A95)
    val warn = Color(0xFFFF9E8A)
}

/** Text that follows the top of the round screen, just inside the system clock. */
@Composable
fun TopCurvedLabel(text: String, color: Color = Palette.muted, inset: Dp = 22.dp) {
    CurvedLayout(modifier = Modifier.fillMaxSize().padding(inset), anchor = 270f) {
        curvedText(text, color = color, fontSize = 13.sp, maxSweepAngle = CurvedTextDefaults.StaticContentMaxSweepAngle)
    }
}

/** Text that follows the bottom edge, reading left to right. */
@Composable
fun BottomCurvedLabel(text: String, color: Color = Palette.muted, inset: Dp = 6.dp) {
    CurvedLayout(
        modifier = Modifier.fillMaxSize().padding(inset),
        anchor = 90f,
        angularDirection = CurvedDirection.Angular.CounterClockwise,
    ) {
        curvedText(text, color = color, fontSize = 13.sp, maxSweepAngle = CurvedTextDefaults.StaticContentMaxSweepAngle)
    }
}

/** A ring around the bezel; [progress] 0..1 is drawn clockwise from 12 o'clock. */
@Composable
fun BezelRing(progress: Float, color: Color, track: Color, width: Dp = 6.dp, inset: Dp = 3.dp) {
    Canvas(Modifier.fillMaxSize().padding(inset)) {
        val stroke = width.toPx()
        val pad = stroke / 2
        val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
        val topLeft = androidx.compose.ui.geometry.Offset(pad, pad)
        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
        val sweep = 360f * progress.coerceIn(0f, 1f)
        if (sweep > 0f) {
            drawArc(color, -90f, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

/** A filled round button used for the big circular controls. */
@Composable
fun RoundButton(
    onClick: () -> Unit,
    size: Dp,
    background: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun SymbolIcon(icon: ImageVector, tint: Color, size: Dp = 22.dp, contentDescription: String? = null) {
    Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size))
}

/** Current time in millis, ticking every [intervalMs]. */
@Composable
fun rememberNow(intervalMs: Long = 500L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** Splits 7:05 into ("오전"/"AM", "7:05") so the period can be shown small. */
fun splitClock(hour: Int, minute: Int, ko: Boolean): Pair<String, String> {
    val h = (hour % 12).let { if (it == 0) 12 else it }
    val period = if (hour < 12) (if (ko) "오전" else "AM") else (if (ko) "오후" else "PM")
    return period to "$h:${minute.toString().padStart(2, '0')}"
}

/** Material symbol paths (24×24), so the app needs no icon library. */
object Symbols {
    private fun icon(name: String, path: String) = ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(pathData = addPathNodes(path), fill = SolidColor(Color.White)).build()

    val Add = icon("add", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    val Check = icon("check", "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z")
    val Delete = icon("delete", "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12zM19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z")
    val Close = icon(
        "close",
        "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z",
    )
    val Moon = icon(
        "bedtime",
        "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9s9,-4.03 9,-9c0,-0.46 -0.04,-0.92 -0.1,-1.36c-0.98,1.37 " +
            "-2.58,2.26 -4.4,2.26c-2.98,0 -5.4,-2.42 -5.4,-5.4c0,-1.81 0.89,-3.42 2.26,-4.4C12.92,3.04 12.46,3 12,3z",
    )
    val Dnd = icon("dnd", "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM17,13H7v-2h10v2z")
    val Vibrate = icon(
        "vibrate",
        "M0,15h2L2,9L0,9v6zM3,17h2L5,7L3,7v10zM22,9v6h2L24,9h-2zM19,17h2L21,7h-2v10zM16.5,3h-9C6.67,3 6,3.67 " +
            "6,4.5v15c0,0.83 0.67,1.5 1.5,1.5h9c0.83,0 1.5,-0.67 1.5,-1.5v-15c0,-0.83 -0.67,-1.5 -1.5,-1.5zM16,19L8,19L8,5h8v14z",
    )
    val Snooze = icon(
        "snooze",
        "M9,11h3.63L9,15.2V17h6v-2h-3.63L15,10.8V9H9v2zM16.056,3.346l1.282,-1.535 4.607,3.85 -1.28,1.54zM3.336,7.19" +
            "l-1.28,-1.536L6.662,1.81l1.28,1.536zM12,6c3.86,0 7,3.14 7,7s-3.14,7 -7,7 -7,-3.14 -7,-7 3.14,-7 7,-7m0,-2" +
            "c-4.97,0 -9,4.03 -9,9s4.03,9 9,9 9,-4.03 9,-9 -4.03,-9 -9,-9z",
    )
    val Pause = icon("pause", "M6,19h4L10,5L6,5v14zM14,5v14h4L18,5h-4z")
    val Play = icon("play", "M8,5v14l11,-7z")
}

/** Small page dots, sitting just above the bottom edge button. */
@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Row(
        // Near the bottom edge: the round screen is still wide enough there for the dots.
        modifier = modifier.padding(bottom = 12.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(if (i == current) 6.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (i == current) Color.White else Color(0xFF55555E)),
            )
        }
    }
}
