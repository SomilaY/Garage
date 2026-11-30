package com.potplant.garage.ui.fuel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.FuelRepository
import com.potplant.garage.domain.model.FuelEntry
import com.potplant.garage.domain.model.FuelSummary
import com.potplant.garage.domain.model.toSummary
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

// Everything the Fuel screen needs, bundled into ONE object: the "order ticket"
// the waiter carries to the table.
data class FuelUiState(
    val carId: Long? = null,
    val currentOdometerKm: Int = 0,
    val entries: List<FuelEntry> = emptyList(),
    val summary: FuelSummary = FuelSummary()
)

@HiltViewModel
class FuelViewModel @Inject constructor(
    carRepository: CarRepository,
    private val fuelRepository: FuelRepository
) : ViewModel() {

    // "Watch the car; whenever it changes, switch to watching THAT car's fill-ups."
    // flatMapLatest = drop the old feed, start the new one.
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<FuelUiState> = carRepository.observeCar()
        .flatMapLatest { car ->
            if (car == null) {
                flowOf(FuelUiState()) // no car yet -> empty ticket
            } else {
                fuelRepository.observeEntries(car.id).map { entries ->
                    FuelUiState(
                        carId = car.id,
                        currentOdometerKm = car.currentOdometerKm,
                        entries = entries,
                        summary = entries.toSummary()
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FuelUiState())

    fun addFillUp(
        odometerKm: Int,
        litres: Double,
        totalCost: Double,
        fullTank: Boolean,
        dateMillis: Long
    ) {
        val carId = uiState.value.carId ?: return // no car, nothing to attach this to
        viewModelScope.launch {
            fuelRepository.addFillUp(carId, odometerKm, litres, totalCost, fullTank, dateMillis)
            // We don't update the screen manually. The database changes, the feed
            // re-emits, and the screen redraws on its own.
        }
    }
}