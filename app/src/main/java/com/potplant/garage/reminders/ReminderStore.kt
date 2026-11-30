package com.potplant.garage.reminders

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// One small settings file on the phone, called "garage_prefs".
private val Context.garageDataStore by preferencesDataStore(name = "garage_prefs")

@Singleton
class ReminderStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val enabledKey = booleanPreferencesKey("reminders_enabled")
    private val lastMileageKey = longPreferencesKey("last_mileage_reminder")

    // Live feed of the on/off switch. Off until the user opts in.
    val remindersEnabled: Flow<Boolean> =
        context.garageDataStore.data.map { it[enabledKey] ?: false }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.garageDataStore.edit { it[enabledKey] = enabled }
    }

    // "How far up the warning ladder have we already gone for this item?"
    // 0 = not at all. The key includes the due date, so a renewed item starts again at 0.
    suspend fun getStage(key: String): Int =
        context.garageDataStore.data.first()[intPreferencesKey("stage_$key")] ?: 0

    suspend fun setStage(key: String, stage: Int) {
        context.garageDataStore.edit { it[intPreferencesKey("stage_$key")] = stage }
    }

    suspend fun lastMileageReminder(): Long =
        context.garageDataStore.data.first()[lastMileageKey] ?: 0L

    suspend fun setLastMileageReminder(millis: Long) {
        context.garageDataStore.edit { it[lastMileageKey] = millis }
    }

    // Forget everything we've warned about (but keep the on/off switch). Used by "Run a check now".
    suspend fun clearHistory() {
        context.garageDataStore.edit { prefs ->
            val enabled = prefs[enabledKey]
            prefs.clear()
            if (enabled != null) prefs[enabledKey] = enabled
        }
    }
}