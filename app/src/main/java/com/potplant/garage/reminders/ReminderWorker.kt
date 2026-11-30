package com.potplant.garage.reminders

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.potplant.garage.widget.GarageWidget
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.flow.first

// The "alarm clock job". Android wakes this up in the background, even if the app is closed.
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val engine: ReminderEngine,
    private val store: ReminderStore
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Only check if the user switched reminders on AND notifications are allowed.
        // (If they're blocked we skip the check entirely, so nothing is marked as
        //  "already warned" and the warning can still come later.)
        val canNotify = NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()
        if (store.remindersEnabled.first() && canNotify) {
            engine.check().forEach { NotificationHelper.show(applicationContext, it) }
        }

        // Every run also refreshes the widget, so "12 days" becomes "11 days" overnight.
        GarageWidget().updateAll(applicationContext)
        return Result.success()
    }
}