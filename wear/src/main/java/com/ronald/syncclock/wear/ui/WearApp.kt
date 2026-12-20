package com.ronald.syncclock.wear.ui

import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ronald.syncclock.shared.model.Alarm
import com.ronald.syncclock.shared.model.ClockTimer
import kotlinx.coroutines.launch
import java.util.UUID

/** Watch status supplied by MainActivity. */
data class WatchStatus(
    val listenerEnabled: Boolean,
    val dndFilter: Int,
    val bedtimeOn: Boolean,
    val canControlBedtime: Boolean,
    val batteryUnrestricted: Boolean,
)

/** Alarm edits go to the phone; each returns false if the phone couldn't be reached. */
data class AlarmEditActions(
    val save: suspend (Alarm) -> Boolean,
    val delete: suspend (String) -> Boolean,
)

data class WatchTimerActions(
    val start: (Long) -> Unit,
    val toggle: (ClockTimer) -> Unit,
    val addMinute: (String) -> Unit,
    val remove: (String) -> Unit,
)

/** Taps on the status page's round toggles. */
data class StatusActions(
    val toggleDnd: () -> Unit,
    val toggleBedtime: () -> Unit,
)

private object Routes {
    const val HOME = "home"
    const val EDIT = "edit"
    const val TIME = "time"
    const val CUSTOM_TIMER = "customTimer"
}

@Composable
fun WearApp(
    alarms: List<Alarm>,
    timers: List<ClockTimer>,
    status: WatchStatus,
    alarmActions: AlarmEditActions,
    timerActions: WatchTimerActions,
    statusActions: StatusActions,
) {
    val nav = rememberSwipeDismissableNavController()
    val scope = rememberCoroutineScope()
    // The nav graph keeps the destination lambdas it was first built with, so
    // they must read state objects, not the plain values passed in here.
    val currentAlarms by rememberUpdatedState(alarms)
    val currentTimers by rememberUpdatedState(timers)
    val currentStatus by rememberUpdatedState(status)
    var draft by remember { mutableStateOf<Alarm?>(null) }
    var isNew by remember { mutableStateOf(false) }

    MaterialTheme {
        AppScaffold {
            SwipeDismissableNavHost(navController = nav, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    HomePager(
                        alarms = currentAlarms,
                        timers = currentTimers,
                        status = currentStatus,
                        timerActions = timerActions,
                        statusActions = statusActions,
                        onCustomTimer = { nav.navigate(Routes.CUSTOM_TIMER) },
                        onAddAlarm = {
                            draft = Alarm(id = UUID.randomUUID().toString(), hour = 7, minute = 0, repeatDays = (1..5).toSet())
                            isNew = true
                            nav.navigate(Routes.EDIT)
                        },
                        onEditAlarm = {
                            draft = it
                            isNew = false
                            nav.navigate(Routes.EDIT)
                        },
                        onToggleAlarm = { alarm, enabled ->
                            scope.launch { alarmActions.save(alarm.copy(enabled = enabled, snoozedUntil = null)) }
                        },
                    )
                }
                composable(Routes.EDIT) {
                    val current = draft ?: return@composable
                    AlarmEditScreen(
                        alarm = current,
                        isNew = isNew,
                        onChange = { draft = it },
                        onPickTime = { nav.navigate(Routes.TIME) },
                        onSave = {
                            scope.launch {
                                if (alarmActions.save(current.copy(enabled = true, snoozedUntil = null))) {
                                    nav.popBackStack(Routes.HOME, inclusive = false)
                                }
                            }
                        },
                        onDelete = {
                            scope.launch {
                                if (alarmActions.delete(current.id)) nav.popBackStack(Routes.HOME, inclusive = false)
                            }
                        },
                    )
                }
                composable(Routes.TIME) {
                    val current = draft ?: return@composable
                    AlarmTimePicker(current.hour, current.minute) { h, m ->
                        draft = current.copy(hour = h, minute = m)
                        nav.popBackStack()
                    }
                }
                composable(Routes.CUSTOM_TIMER) {
                    CustomTimerPicker { durationMs ->
                        if (durationMs > 0) timerActions.start(durationMs)
                        nav.popBackStack()
                    }
                }
            }
        }
    }
}

/** Home: three round pages side by side — timers, alarms, status. */
@Composable
private fun HomePager(
    alarms: List<Alarm>,
    timers: List<ClockTimer>,
    status: WatchStatus,
    timerActions: WatchTimerActions,
    statusActions: StatusActions,
    onCustomTimer: () -> Unit,
    onAddAlarm: () -> Unit,
    onEditAlarm: (Alarm) -> Unit,
    onToggleAlarm: (Alarm, Boolean) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState) { page ->
            when (page) {
                0 -> TimerPage(timers, timerActions, isCurrentPage = pagerState.currentPage == 0, onCustom = onCustomTimer)
                1 -> AlarmPage(alarms, onAdd = onAddAlarm, onEdit = onEditAlarm, onToggle = onToggleAlarm)
                else -> StatusPage(status, statusActions)
            }
        }
        // Show the dots while paging and briefly after, like Wear's own pagers:
        // at the bottom edge they'd otherwise sit on the alarm page's edge button.
        var dotsVisible by remember { mutableStateOf(true) }
        LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
            dotsVisible = true
            if (!pagerState.isScrollInProgress) {
                delay(2_000)
                dotsVisible = false
            }
        }
        AnimatedVisibility(
            visible = dotsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            PageDots(count = 3, current = pagerState.currentPage)
        }
    }
}
