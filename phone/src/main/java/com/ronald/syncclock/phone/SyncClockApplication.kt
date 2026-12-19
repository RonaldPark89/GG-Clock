package com.ronald.syncclock.phone

import android.app.Application
import com.ronald.syncclock.phone.alarm.AlarmRepository
import com.ronald.syncclock.phone.ring.RingActivity
import com.ronald.syncclock.shared.core.SyncClockCore

class SyncClockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmRepository.init(this)
        SyncClockCore.init(
            context = this,
            alarms = AlarmRepository,
            ringActivity = RingActivity::class.java,
            mainActivity = MainActivity::class.java,
            playSound = true,
        )
        // Make sure the watch has the latest list, e.g. after it was reinstalled.
        AlarmRepository.publish()
    }
}
