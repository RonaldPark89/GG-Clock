package com.ronald.syncclock.phone.ui

import com.ronald.syncclock.shared.ring.SoundPreview
import com.ronald.syncclock.shared.alarm.AlarmSounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ronald.syncclock.shared.R
import com.ronald.syncclock.shared.core.WheelMath
import com.ronald.syncclock.shared.core.WheelSlot
import com.ronald.syncclock.shared.model.Alarm

@Composable
private fun TopBar(title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            SymbolIcon(Symbols.Back, tint = Color.White, size = 24.dp, contentDescription = stringResource(R.string.back))
        }
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 4.dp))
        action?.invoke()
    }
}

/** Set timer: the time wheel (hours · minutes · seconds), quick add, Start. */
@Composable
fun SetTimerScreen(onStart: (Long) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var total by rememberSaveable { mutableLongStateOf(5 * 60L) }
    var focused by rememberSaveable { mutableIntStateOf(1) }
    val (h, m, s) = WheelMath.hms(total)
    val slots = listOf(
        WheelSlot(h, 0..23, stringResource(R.string.unit_hr)),
        WheelSlot(m, 0..59, stringResource(R.string.unit_min)),
        WheelSlot(s, 0..59, stringResource(R.string.unit_sec)),
    )
    Surface(color = Palette.background, contentColor = Color.White) { Column(
        Modifier.fillMaxSize().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopBar(stringResource(R.string.set_timer), onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(310.dp), contentAlignment = Alignment.Center) {
                ProgressRing(1f, Palette.timer, Palette.timerDim, 4.dp, Modifier.fillMaxSize())
                TimeWheel(
                    slots = slots, focused = focused, onFocus = { focused = it },
                    onStep = { i, d ->
                        val v = slots.mapIndexed { k, sl -> if (k == i) WheelMath.step(sl.value, d, sl.range) else sl.value }
                        total = WheelMath.seconds(v[0], v[1], v[2])
                    },
                    accent = Palette.timer, accentDim = Palette.timerDim,
                )
            }
            Text(stringResource(R.string.wheel_hint), fontSize = 12.5.sp, color = Palette.faint, modifier = Modifier.padding(top = 16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 18.dp)) {
                listOf(1, 5, 10).forEach { n ->
                    QuickChip(stringResource(R.string.plus_minutes, n)) {
                        total = WheelMath.seconds(23, 59, 59).coerceAtMost(total + n * 60L)
                    }
                }
            }
        }
        PrimaryCircle(
            label = stringResource(R.string.start), icon = Symbols.Play, color = Palette.timer, onColor = Palette.onTimer,
            enabled = total > 0, onClick = { onStart(total * 1000) },
        )
    } }
}

/** Set alarm: the same wheel (hour · minute · AM/PM), repeat days, label, vibrate, Save. */
@Composable
fun SetAlarmScreen(initial: Alarm, isNew: Boolean, onSave: (Alarm) -> Unit, onDelete: () -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var alarm by remember { mutableStateOf(initial) }
    var focused by rememberSaveable { mutableIntStateOf(0) }
    val (h12, pm) = WheelMath.to12h(alarm.hour)
    val slots = listOf(
        WheelSlot(h12, 1..12, stringResource(R.string.unit_hr)),
        WheelSlot(alarm.minute, 0..59, stringResource(R.string.unit_min)),
    )
    Surface(color = Palette.background, contentColor = Color.White) { Column(
        Modifier.fillMaxSize().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopBar(stringResource(if (isNew) R.string.set_alarm else R.string.edit_alarm), onBack) {
            if (!isNew) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                    SymbolIcon(Symbols.Delete, tint = Palette.muted, contentDescription = stringResource(R.string.delete_alarm))
                }
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(310.dp), contentAlignment = Alignment.Center) {
                ProgressRing(1f, Palette.alarm, Palette.alarmDim, 4.dp, Modifier.fillMaxSize())
                TimeWheel(
                    slots = slots, focused = focused, onFocus = { focused = it },
                    onStep = { i, d ->
                        alarm = if (i == 0) alarm.copy(hour = WheelMath.to24h(WheelMath.step(h12, d, 1..12), pm))
                        else alarm.copy(minute = WheelMath.step(alarm.minute, d, 0..59))
                    },
                    accent = Palette.alarm, accentDim = Palette.alarmDim,
                    trailing = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(start = 10.dp, bottom = 20.dp),
                        ) {
                            listOf(false to R.string.am, true to R.string.pm).forEach { (isPm, label) ->
                                val on = isPm == pm
                                Text(
                                    stringResource(label), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                    color = if (on) Palette.onAlarm else Palette.faint,
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                        .background(if (on) Palette.alarm else Color.Transparent)
                                        .clickable { alarm = alarm.copy(hour = WheelMath.to24h(h12, isPm)) }
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    },
                )
            }
            Text(stringResource(R.string.wheel_hint), fontSize = 12.5.sp, color = Palette.faint, modifier = Modifier.padding(top = 16.dp))
            Spacer(Modifier.height(18.dp))
            DayRow(alarm.repeatDays) { alarm = alarm.copy(repeatDays = it) }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = alarm.label,
                onValueChange = { alarm = alarm.copy(label = it) },
                placeholder = { Text(stringResource(R.string.label)) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.alarm, unfocusedBorderColor = Palette.outline, cursorColor = Palette.alarm,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            var pickingSound by remember { mutableStateOf(false) }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp))
                    .clickable { pickingSound = true }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SymbolIcon(Symbols.Music, tint = Palette.muted, size = 20.dp)
                Text(stringResource(R.string.sound), fontSize = 15.sp, color = Palette.muted,
                    modifier = Modifier.weight(1f).padding(start = 10.dp))
                Text(stringResource(AlarmSounds.find(alarm.sound).name), fontSize = 15.sp, color = Palette.alarm,
                    fontWeight = FontWeight.SemiBold)
            }
            if (pickingSound) {
                SoundPicker(selected = alarm.sound, onPick = { alarm = alarm.copy(sound = it) }, onDismiss = { pickingSound = false })
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                SymbolIcon(Symbols.Vibrate, tint = Palette.muted, size = 20.dp)
                Text(stringResource(R.string.vibrate), fontSize = 15.sp, color = Palette.muted,
                    modifier = Modifier.weight(1f).padding(start = 10.dp))
                Switch(
                    checked = alarm.vibrate,
                    onCheckedChange = { alarm = alarm.copy(vibrate = it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Palette.alarm, checkedTrackColor = Palette.alarmDim, checkedBorderColor = Color.Transparent,
                        uncheckedThumbColor = Color(0xFF6A7570), uncheckedTrackColor = Color(0xFF2C3632),
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
        PrimaryCircle(
            label = stringResource(R.string.save), icon = Symbols.Check, color = Palette.alarm, onColor = Palette.onAlarm,
            onClick = { onSave(alarm.copy(label = alarm.label.trim())) },
        )
    } }
}

/** The one main button at the bottom of Set timer / Set alarm. */
@Composable
private fun PrimaryCircle(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onColor: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    RoundButton(
        onClick = { if (enabled) onClick() },
        size = 84.dp,
        background = if (enabled) color else Palette.surface,
        modifier = Modifier.padding(vertical = 20.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SymbolIcon(icon, tint = if (enabled) onColor else Palette.faint, size = 30.dp)
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (enabled) onColor else Palette.faint)
        }
    }
}

/** Pick an alarm sound; tapping one plays it once at alarm volume. */
@Composable
private fun SoundPicker(selected: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val preview = remember { SoundPreview(context) }
    DisposableEffect(Unit) { onDispose { preview.stop() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.surface,
        title = { Text(stringResource(R.string.sound)) },
        text = {
            Column {
                Text(stringResource(R.string.sound_tap_to_preview), fontSize = 13.sp, color = Palette.faint,
                    modifier = Modifier.padding(bottom = 8.dp))
                AlarmSounds.all.forEach { sound ->
                    val on = sound.id == selected
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (on) Palette.alarmDim else Color.Transparent)
                            .clickable { onPick(sound.id); preview.play(sound.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SymbolIcon(Symbols.Music, tint = if (on) Palette.alarm else Palette.faint, size = 18.dp)
                        Text(stringResource(sound.name), fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 12.dp),
                            color = if (on) Palette.alarm else Color.White, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                        if (on) SymbolIcon(Symbols.Check, tint = Palette.alarm, size = 20.dp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done), color = Palette.alarm) } },
    )
}
