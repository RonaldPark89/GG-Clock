package com.ronald.syncclock.phone

import android.app.Application
import com.ronald.syncclock.phone.alarm.AlarmNotifications
import com.ronald.syncclock.phone.alarm.AlarmRepository
import com.ronald.syncclock.phone.alarm.AlarmScheduler

class SyncClockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmRepository.init(this)
        AlarmNotifications.createChannel(this)
        AlarmScheduler.scheduleAll(this, AlarmRepository.alarms.value)
    }
}
