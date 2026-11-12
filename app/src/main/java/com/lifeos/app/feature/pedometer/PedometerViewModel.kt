package com.lifeos.app.feature.pedometer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.feature.pedometer.data.StepDao
import com.lifeos.app.feature.pedometer.data.StepEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class PedometerUiState(
    val todaySteps: Int = 0,
    val goalSteps: Int = 8000,
    val history: List<StepEntity> = emptyList(),
    val hasSensor: Boolean = true
)

@HiltViewModel
class PedometerViewModel @Inject constructor(
    private val stepDao: StepDao
) : ViewModel() {

    val uiState: StateFlow<PedometerUiState> = stepDao.getLast30Days()
        .map { history ->
            val today = LocalDate.now().toString()
            val todaySteps = history.firstOrNull { it.date == today }?.steps ?: 0
            PedometerUiState(
                todaySteps = todaySteps,
                history = history
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PedometerUiState()
        )
}
