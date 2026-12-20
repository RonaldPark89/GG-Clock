package app.ggclock.phone

import android.app.Application
import app.ggclock.phone.alarm.AlarmRepository
import app.ggclock.phone.ring.RingActivity
import app.ggclock.shared.core.GGClockCore

class GGClockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmRepository.init(this)
        GGClockCore.init(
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
