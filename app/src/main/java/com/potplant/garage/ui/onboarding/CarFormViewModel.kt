package com.potplant.garage.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.domain.model.Car
import com.potplant.garage.domain.model.CarDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CarFormViewModel @Inject constructor(
    private val carRepository: CarRepository
) : ViewModel() {

    // The current car (used to pre-fill the edit form).
    val car: StateFlow<Car?> = carRepository.observeCar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Three possible answers to "do we have a car?":
    //   null  = still loading (show a blank screen, so onboarding doesn't flash for a split second)
    //   false = no car yet     (show onboarding)
    //   true  = we have one    (show the app)
    val hasCar: StateFlow<Boolean?> = carRepository.observeCar()
        .map<Car?, Boolean?> { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // One save button for both jobs: update if a car exists, otherwise create.
    fun save(draft: CarDraft) {
        viewModelScope.launch {
            val existing = carRepository.observeCar().first()
            if (existing == null) carRepository.createCar(draft)
            else carRepository.updateCar(existing.id, draft)
        }
    }
}