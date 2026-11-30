package com.potplant.garage.ui.units

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.units.UnitSettingsStore
import com.potplant.garage.domain.model.UnitFormatter
import com.potplant.garage.domain.model.UnitSettings
import com.potplant.garage.domain.model.UnitSystem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UnitsViewModel @Inject constructor(
    private val store: UnitSettingsStore
) : ViewModel() {

    val settings: StateFlow<UnitSettings> = store.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UnitSettings.defaultsForPhone())

    val formatter: StateFlow<UnitFormatter> = settings
        .map { UnitFormatter(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UnitFormatter(UnitSettings.defaultsForPhone()))

    fun setSystem(system: UnitSystem) { viewModelScope.launch { store.setSystem(system) } }
    fun setCurrency(code: String) { viewModelScope.launch { store.setCurrency(code) } }
}
