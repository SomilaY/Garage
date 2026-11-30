package com.potplant.garage.ui.renewals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.potplant.garage.data.local.entity.RenewalType
import com.potplant.garage.data.repository.CarRepository
import com.potplant.garage.data.repository.RenewalRepository
import com.potplant.garage.domain.model.RenewalItem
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

data class RenewalUiState(
    val carId: Long? = null,
    val items: List<RenewalItem> = emptyList()
)

@HiltViewModel
class RenewalViewModel @Inject constructor(
    carRepository: CarRepository,
    private val renewalRepository: RenewalRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<RenewalUiState> = carRepository.observeCar()
        .flatMapLatest { car ->
            if (car == null) flowOf(RenewalUiState())
            else renewalRepository.observeItems(car.id).map { RenewalUiState(car.id, it) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RenewalUiState())

    fun setDueDate(type: RenewalType, dueDateMillis: Long) {
        val carId = uiState.value.carId ?: return
        viewModelScope.launch { renewalRepository.setDueDate(carId, type, dueDateMillis) }
    }
}