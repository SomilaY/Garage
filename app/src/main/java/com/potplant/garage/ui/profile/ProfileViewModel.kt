package com.potplant.garage.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.FuelRepository
import com.potplant.garage.data.repository.ServiceRepository
import com.potplant.garage.domain.model.Car
import com.potplant.garage.reminders.ReminderScheduler
import com.potplant.garage.reminders.ReminderStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val car: Car? = null,
    val fillUpCount: Int = 0,
    val serviceCount: Int = 0
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val carRepository: CarRepository,
    fuelRepository: FuelRepository,
    serviceRepository: ServiceRepository,
    private val reminderStore: ReminderStore,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ProfileUiState> = carRepository.observeCar()
        .flatMapLatest { car ->
            if (car == null) {
                flowOf(ProfileUiState())
            } else {
                // We only need the COUNTS of fill-ups and services for the "records" rows.
                combine(
                    fuelRepository.observeEntries(car.id),
                    serviceRepository.observeItems(car.id)
                ) { fuel, service -> ProfileUiState(car, fuel.size, service.size) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    // Live value for the Profile screen's reminders switch.
    val remindersEnabled: StateFlow<Boolean> = reminderStore.remindersEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { reminderStore.setRemindersEnabled(enabled) }
    }

    // For testing: forget past warnings, then run a fresh check immediately.
    fun checkRemindersNow() {
        viewModelScope.launch {
            reminderStore.clearHistory()
            reminderScheduler.runNow()
        }
    }

    fun deleteCar() {
        val id = uiState.value.car?.id ?: return
        viewModelScope.launch { carRepository.deleteCar(id) }
        // Once the car is gone, AppRoot notices (hasCar -> false) and shows onboarding.
    }
}