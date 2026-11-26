package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.repository.StaffRepository
import com.example.dacs3.util.UiState
import kotlinx.coroutines.launch

data class StaffDashboardData(
    val newOrders: Int = 0,
    val preparingOrders: Int = 0,
    val deliveringOrders: Int = 0,
    val completedOrders: Int = 0
)

class StaffDashboardViewModel(private val repository: StaffRepository) : ViewModel() {

    private val _metricsState = MutableLiveData<UiState<StaffDashboardData>>()
    val metricsState: LiveData<UiState<StaffDashboardData>> = _metricsState

    fun loadMetrics() {
        _metricsState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getDashboardMetrics()
            result.fold(
                onSuccess = { map ->
                    val data = StaffDashboardData(
                        newOrders = (map["newOrders"] as? Number)?.toInt() ?: 0,
                        preparingOrders = (map["preparingOrders"] as? Number)?.toInt() ?: 0,
                        deliveringOrders = (map["deliveringOrders"] as? Number)?.toInt() ?: 0,
                        completedOrders = (map["completedOrders"] as? Number)?.toInt() ?: 0
                    )
                    _metricsState.postValue(UiState.Success(data))
                },
                onFailure = { error ->
                    _metricsState.postValue(UiState.Error(error.message ?: "Failed to load staff metrics"))
                }
            )
        }
    }
}

class StaffDashboardViewModelFactory(private val repository: StaffRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StaffDashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StaffDashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
