package com.potplant.garage.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.FuelRepository
import com.potplant.garage.data.repository.RenewalRepository
import com.potplant.garage.data.repository.ServiceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

// Watches the data; whenever ANYTHING changes, redraws the widget.
@Singleton
class WidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val carRepository: CarRepository,
    private val fuelRepository: FuelRepository,
    private val serviceRepository: ServiceRepository,
    private val renewalRepository: RenewalRepository
) {
    // A coroutine scope that lives as long as the app process does.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    fun start() {
        scope.launch {
            carRepository.observeCar()
                .flatMapLatest { car ->
                    if (car == null) flowOf(Unit)
                    else combine(
                        fuelRepository.observeEntries(car.id),
                        serviceRepository.observeItems(car.id),
                        renewalRepository.observeItems(car.id)
                    ) { _, _, _ -> }          // we only care THAT something changed, not what
                }
                // Several changes in quick succession (e.g. saving a fill-up) -> redraw once.
                .debounce(500)
                .collect { GarageWidget().updateAll(context) }
        }
    }
}