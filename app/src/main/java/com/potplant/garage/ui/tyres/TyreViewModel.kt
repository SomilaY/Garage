package com.potplant.garage.ui.tyres

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.local.entity.TyrePosition
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.TyreRepository
import com.potplant.garage.domain.model.TyreInfo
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
import kotlin.math.roundToInt

data class TyreUiState(
    val carId: Long? = null,
    val tyres: List<TyreInfo> = emptyList()
) {
    // Average of the four wheels, as a whole-number percentage.
    val overallHealthPercent: Int
        get() = if (tyres.isEmpty()) 0 else (tyres.map { it.health }.average() * 100).roundToInt()
}

@HiltViewModel
class TyreViewModel @Inject constructor(
    carRepository: CarRepository,
    private val tyreRepository: TyreRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TyreUiState> = carRepository.observeCar()
        .flatMapLatest { car ->
            if (car == null) {
                flowOf(TyreUiState())
            } else {
                tyreRepository.ensureTyres(car.id) // make sure the four wheels exist first
                tyreRepository.observeTyres(car.id).map { TyreUiState(car.id, it) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TyreUiState())

    // Each action: grab the car id (or do nothing), then ask the repository.
    // The screen updates itself when the database changes.
    fun rotate() = withCar { tyreRepository.rotate(it) }

    fun logPressures(pressures: Map<TyrePosition, Double>) =
        withCar { tyreRepository.logPressures(it, pressures) }

    fun updateReading(position: TyrePosition, treadMm: Double, psi: Double) =
        withCar { tyreRepository.updateReading(it, position, treadMm, psi) }

    fun replace(position: TyrePosition, brand: String) =
        withCar { tyreRepository.replace(it, position, brand) }

    private fun withCar(block: suspend (carId: Long) -> Unit) {
        val carId = uiState.value.carId ?: return
        viewModelScope.launch { block(carId) }
    }
}