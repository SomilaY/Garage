package com.potplant.garage

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.potplant.garage.reminders.NotificationHelper
import com.potplant.garage.reminders.ReminderScheduler
import com.potplant.garage.widget.WidgetRefresher
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class GarageApp : Application(), Configuration.Provider {

    // Hilt fills these in automatically, right at the start of onCreate().
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var widgetRefresher: WidgetRefresher

    // "WorkManager: when you need to build a worker, use Hilt's factory."
    // (On older WorkManager versions this is a function: getWorkManagerConfiguration().)
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        reminderScheduler.schedulePeriodic()   // the daily alarm
        widgetRefresher.start()                // keep the widget live while the app runs
    }
}