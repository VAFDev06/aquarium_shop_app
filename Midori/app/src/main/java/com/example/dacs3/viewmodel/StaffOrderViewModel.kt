package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.OrderDTO
import com.example.dacs3.repository.StaffRepository
import com.example.dacs3.util.UiState
import kotlinx.coroutines.launch

class StaffOrderViewModel(private val repository: StaffRepository) : ViewModel() {

    private val _ordersState = MutableLiveData<UiState<List<OrderDTO>>>()
    val ordersState: LiveData<UiState<List<OrderDTO>>> = _ordersState

    private var currentFilterStatus = "confirmed"

    fun loadOrders(status: String) {
        currentFilterStatus = status
        _ordersState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getOrdersByStatus(status)
            result.fold(
                onSuccess = { orders ->
                    _ordersState.postValue(UiState.Success(orders))
                },
                onFailure = { error ->
                    _ordersState.postValue(UiState.Error(error.message ?: "Failed to load orders"))
                }
            )
        }
    }

    fun refresh() {
        loadOrders(currentFilterStatus)
    }
}

class StaffOrderViewModelFactory(private val repository: StaffRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StaffOrderViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StaffOrderViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
