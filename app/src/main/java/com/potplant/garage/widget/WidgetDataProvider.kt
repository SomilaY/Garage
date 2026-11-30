package com.potplant.garage.widget

import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.FuelRepository
import com.potplant.garage.data.repository.RenewalRepository
import com.potplant.garage.data.repository.ServiceRepository
import com.potplant.garage.domain.model.Deadline
import com.potplant.garage.domain.model.calculateNextService
import com.potplant.garage.domain.model.estimateFuelLevelPercent
import com.potplant.garage.domain.model.soonestDeadline
import com.potplant.garage.domain.model.toSummary
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

// What the widget displays.
data class WidgetData(
    val carName: String,
    val fuelLevelPercent: Int?,
    val deadline: Deadline?
)

@Singleton
class WidgetDataProvider @Inject constructor(
    private val carRepository: CarRepository,
    private val fuelRepository: FuelRepository,
    private val serviceRepository: ServiceRepository,
    private val renewalRepository: RenewalRepository
) {
    // null = no car yet (the widget then says "Open Garage to add your car").
    suspend fun load(): WidgetData? {
        val car = carRepository.observeCar().first() ?: return null
        val fuel = fuelRepository.observeEntries(car.id).first()
        val services = serviceRepository.observeItems(car.id).first()
        val renewals = renewalRepository.observeItems(car.id).first()

        return WidgetData(
            carName = car.displayName,
            fuelLevelPercent = estimateFuelLevelPercent(car, fuel, fuel.toSummary().averageEconomy),
            deadline = soonestDeadline(renewals, calculateNextService(car, services))
        )
    }
}