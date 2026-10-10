package com.smartpoultry.app.ui.screens.environmental

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartpoultry.app.domain.model.EnvironmentalDemoThresholds
import com.smartpoultry.app.domain.model.EnvironmentalReading
import com.smartpoultry.app.domain.repository.EnvironmentalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EnvironmentalUiState(
    val availableFarms: List<Int> = emptyList(),
    val selectedFarmId: Int? = null,
    val activeDataset: List<EnvironmentalReading> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val playbackSpeedMs: Long = 2500L,
    val thresholds: EnvironmentalDemoThresholds = EnvironmentalDemoThresholds.DEFAULT,
    val isLoading: Boolean = true
) {
    val currentReading: EnvironmentalReading?
        get() = activeDataset.getOrNull(currentIndex)

    val historicalReadings: List<EnvironmentalReading>
        get() = activeDataset

    val isEndOfData: Boolean
        get() = activeDataset.isNotEmpty() && currentIndex >= activeDataset.size - 1
}

@HiltViewModel
class EnvironmentalViewModel @Inject constructor(
    private val repository: EnvironmentalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EnvironmentalUiState())
    val uiState: StateFlow<EnvironmentalUiState> = _uiState.asStateFlow()

    private var playbackJob: Job? = null

    init {
        loadData()
    }

    private fun loadData() {
        val farms = repository.getAvailableFarms()
        val allReadings = repository.getAllReadings()
        _uiState.update {
            it.copy(
                availableFarms = farms,
                selectedFarmId = null,
                activeDataset = allReadings,
                currentIndex = 0,
                isPlaying = false,
                isLoading = false
            )
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    fun startPlayback() {
        if (_uiState.value.activeDataset.isEmpty()) return

        // If at the end, restart from 0
        if (_uiState.value.isEndOfData) {
            _uiState.update { it.copy(currentIndex = 0) }
        }

        _uiState.update { it.copy(isPlaying = true) }
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (isActive) {
                delay(_uiState.value.playbackSpeedMs)
                val currentState = _uiState.value
                if (!currentState.isPlaying) break

                if (currentState.currentIndex < currentState.activeDataset.size - 1) {
                    _uiState.update { it.copy(currentIndex = it.currentIndex + 1) }
                } else {
                    // Reached end of data - stop playback gracefully
                    _uiState.update { it.copy(isPlaying = false) }
                    break
                }
            }
        }
    }

    fun pausePlayback() {
        playbackJob?.cancel()
        playbackJob = null
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun stepForward() {
        pausePlayback()
        val state = _uiState.value
        if (state.currentIndex < state.activeDataset.size - 1) {
            _uiState.update { it.copy(currentIndex = it.currentIndex + 1) }
        }
    }

    fun stepBackward() {
        pausePlayback()
        val state = _uiState.value
        if (state.currentIndex > 0) {
            _uiState.update { it.copy(currentIndex = it.currentIndex - 1) }
        }
    }

    fun resetPlayback() {
        pausePlayback()
        _uiState.update { it.copy(currentIndex = 0) }
    }

    fun selectFarm(farmId: Int?) {
        pausePlayback()
        val dataset = if (farmId == null) {
            repository.getAllReadings()
        } else {
            repository.getReadingsByFarm(farmId)
        }

        _uiState.update {
            it.copy(
                selectedFarmId = farmId,
                activeDataset = dataset,
                currentIndex = 0
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
    }
}
