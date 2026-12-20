package app.ggclock.wear

import android.app.Application
import app.ggclock.shared.core.GGClockCore
import app.ggclock.wear.alarm.AlarmReplica
import app.ggclock.wear.ring.RingActivity

class WearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmReplica.init(this)
        GGClockCore.init(
            context = this,
            alarms = AlarmReplica,
            ringActivity = RingActivity::class.java,
            mainActivity = MainActivity::class.java,
            // Vibrate only, like Pixel Watch's own alarms.
            playSound = false,
        )
    }
}
