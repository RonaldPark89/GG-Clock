package com.ronald.syncclock.wear

import android.app.Application
import com.ronald.syncclock.shared.core.SyncClockCore
import com.ronald.syncclock.wear.alarm.AlarmReplica
import com.ronald.syncclock.wear.ring.RingActivity

class WearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmReplica.init(this)
        SyncClockCore.init(
            context = this,
            alarms = AlarmReplica,
            ringActivity = RingActivity::class.java,
            mainActivity = MainActivity::class.java,
            // Vibrate only, like Pixel Watch's own alarms.
            playSound = false,
        )
    }
}
