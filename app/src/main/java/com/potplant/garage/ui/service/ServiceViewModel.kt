package com.potplant.garage.ui.service

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.ServiceRepository
import com.potplant.garage.domain.model.ServiceItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// The "order ticket" for the Service screen.
data class ServiceUiState(
    val carId: Long? = null,
    val currentOdometerKm: Int = 0,
    val items: List<ServiceItem> = emptyList()
) {
    // Derived, never stored (same rule as always).
    val totalSpent: Double get() = items.sumOf { it.cost }
}

@HiltViewModel
class ServiceViewModel @Inject constructor(
    carRepository: CarRepository,
    private val serviceRepository: ServiceRepository
) : ViewModel() {

    // Same pattern as FuelViewModel: watch the car, then watch THAT car's service records.
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ServiceUiState> = carRepository.observeCar()
        .flatMapLatest { car ->
            if (car == null) flowOf(ServiceUiState())
            else serviceRepository.observeItems(car.id).map { items ->
                ServiceUiState(car.id, car.currentOdometerKm, items)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ServiceUiState())

    fun addRecord(
        title: String, dateMillis: Long, odometerKm: Int,
        cost: Double, workshop: String, notes: String
    ) {
        val carId = uiState.value.carId ?: return
        viewModelScope.launch {
            serviceRepository.addRecord(carId, title, dateMillis, odometerKm, cost, workshop, notes)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { serviceRepository.delete(id) }
    }
}