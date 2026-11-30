package com.potplant.garage.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.FuelRepository
import com.potplant.garage.data.repository.ServiceRepository
import com.potplant.garage.domain.model.FuelAnalytics
import com.potplant.garage.domain.model.MonthPoint
import com.potplant.garage.domain.model.OdometerReading
import com.potplant.garage.domain.model.OwnershipCost
import com.potplant.garage.domain.model.ServiceAnalytics
import com.potplant.garage.domain.model.YearTotal
import com.potplant.garage.domain.model.toAnalytics
import com.potplant.garage.domain.model.toMonthlyDistance
import com.potplant.garage.domain.model.toServiceAnalytics
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Everything the Statistics screen needs on one "order ticket".
data class StatsUiState(
    val analytics: FuelAnalytics = FuelAnalytics(),          // fuel (unchanged name, so Step 9 code still works)
    val service: ServiceAnalytics = ServiceAnalytics(),
    val ownership: OwnershipCost? = null,
    val monthlyDistance: List<MonthPoint> = emptyList(),
    val yearlyDistance: List<YearTotal> = emptyList(),
    val distanceOwnedKm: Int = 0
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    carRepository: CarRepository,
    fuelRepository: FuelRepository,
    serviceRepository: ServiceRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<StatsUiState> = carRepository.observeCar()
        .flatMapLatest { car ->
            if (car == null) {
                flowOf(StatsUiState())
            } else {
                // combine = whenever ANY of these feeds changes, rebuild the whole ticket.
                combine(
                    fuelRepository.observeEntries(car.id),
                    serviceRepository.observeItems(car.id)
                ) { fuel, service ->

                    // Every fuel log and service record carries a date + odometer reading.
                    val readings = fuel.map { OdometerReading(it.dateMillis, it.odometerKm) } +
                            service.map { OdometerReading(it.dateMillis, it.odometerKm) }

                    val monthly = readings.toMonthlyDistance()

                    // Yearly distance = add up that year's months.
                    val yearly = monthly
                        .groupBy { it.month.year }
                        .map { (year, months) -> YearTotal(year, months.sumOf { it.value.toDouble() }) }
                        .sortedBy { it.year }

                    StatsUiState(
                        analytics = fuel.toAnalytics(),
                        service = service.toServiceAnalytics(),
                        ownership = OwnershipCost(
                            purchasePrice = car.purchasePrice,
                            fuel = fuel.sumOf { it.totalCost },
                            service = service.sumOf { it.cost }
                        ),
                        monthlyDistance = monthly,
                        yearlyDistance = yearly,
                        distanceOwnedKm = (car.currentOdometerKm - car.purchaseOdometerKm).coerceAtLeast(0)
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}