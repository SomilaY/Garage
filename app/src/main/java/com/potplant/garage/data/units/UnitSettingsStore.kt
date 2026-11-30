package com.potplant.garage.data.units

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.potplant.garage.domain.model.UnitSettings
import com.potplant.garage.domain.model.UnitSystem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// A separate file from the reminders preferences DataStore.
private val Context.unitsDataStore by preferencesDataStore(name = "garage_units")

@Singleton
class UnitSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val systemKey = stringPreferencesKey("unit_system")
    private val currencyKey = stringPreferencesKey("currency_code")
    private val phoneDefaults = UnitSettings.defaultsForPhone()

    val settings: Flow<UnitSettings> = context.unitsDataStore.data.map { prefs ->
        UnitSettings(
            system = prefs[systemKey]?.let { saved -> UnitSystem.entries.firstOrNull { it.name == saved } }
                ?: phoneDefaults.system,
            currencyCode = prefs[currencyKey] ?: phoneDefaults.currencyCode
        )
    }

    suspend fun setSystem(system: UnitSystem) {
        context.unitsDataStore.edit { it[systemKey] = system.name }
    }

    suspend fun setCurrency(code: String) {
        context.unitsDataStore.edit { it[currencyKey] = code }
    }
}
