package com.potplant.garage.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.local.entity.RenewalType
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.FuelRepository
import com.potplant.garage.data.repository.RenewalRepository
import com.potplant.garage.data.repository.ServiceRepository
import com.potplant.garage.data.repository.TyreRepository
import com.potplant.garage.domain.model.Car
import com.potplant.garage.domain.model.NextService
import com.potplant.garage.domain.model.RenewalItem
import com.potplant.garage.domain.model.calculateNextService
import com.potplant.garage.domain.model.estimateFuelLevelPercent
import com.potplant.garage.domain.model.toSummary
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
import kotlin.math.roundToInt

// Everything the Home dashboard shows, on one "order ticket".
data class HomeUiState(
    val car: Car? = null,
    // vehicle health
    val fuelLevelPercent: Int? = null,
    val nextService: NextService? = null,
    val insurance: RenewalItem? = null,
    val tyreHealthPercent: Int? = null,
    // quick stats
    val distanceDrivenKm: Int = 0,
    val fuelSpend: Double = 0.0,
    val avgEconomy: Double? = null,
    val serviceSpend: Double = 0.0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val carRepository: CarRepository,
    private val tyreRepository: TyreRepository,
    renewalRepository: RenewalRepository,
    fuelRepository: FuelRepository,
    serviceRepository: ServiceRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = carRepository.observeCar()
        .flatMapLatest { car ->
            if (car == null) {
                flowOf(HomeUiState())
            } else {
                tyreRepository.ensureTyres(car.id)

                // Four live feeds in, one ticket out. Whenever ANY of them changes,
                // the dashboard is recalculated and every card updates.
                combine(
                    tyreRepository.observeTyres(car.id),
                    renewalRepository.observeItems(car.id),
                    fuelRepository.observeEntries(car.id),
                    serviceRepository.observeItems(car.id)
                ) { tyres, renewals, fuel, services ->
                    val fuelSummary = fuel.toSummary()

                    HomeUiState(
                        car = car,
                        fuelLevelPercent = estimateFuelLevelPercent(car, fuel, fuelSummary.averageEconomy),
                        nextService = calculateNextService(car, services),
                        insurance = renewals.firstOrNull { it.type == RenewalType.INSURANCE },
                        tyreHealthPercent = if (tyres.isEmpty()) null
                        else (tyres.map { it.health }.average() * 100).roundToInt(),
                        distanceDrivenKm = (car.currentOdometerKm - car.purchaseOdometerKm).coerceAtLeast(0),
                        fuelSpend = fuelSummary.totalSpend,
                        avgEconomy = fuelSummary.averageEconomy,
                        serviceSpend = services.sumOf { it.cost }
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun updateOdometer(km: Int) {
        val carId = uiState.value.car?.id ?: return
        viewModelScope.launch { carRepository.updateOdometer(carId, km) }
    }
}