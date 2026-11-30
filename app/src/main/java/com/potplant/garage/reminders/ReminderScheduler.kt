package com.potplant.garage.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // "Run the check about once a day." KEEP = if it's already scheduled, leave it alone
    // (otherwise every app launch would restart the countdown).
    // Android chooses the exact time to save battery, so don't expect 9:00 sharp.
    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "garage_reminders", ExistingPeriodicWorkPolicy.KEEP, request
        )
    }

    // Run the check immediately, once (used by the "Run a check now" button).
    fun runNow() {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<ReminderWorker>().build())
    }
}