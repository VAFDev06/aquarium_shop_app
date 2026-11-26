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

class StaffOrderDetailViewModel(private val repository: StaffRepository) : ViewModel() {

    private val _orderDetailState = MutableLiveData<UiState<OrderDTO>>()
    val orderDetailState: LiveData<UiState<OrderDTO>> = _orderDetailState

    private val _actionState = MutableLiveData<UiState<String>>()
    val actionState: LiveData<UiState<String>> = _actionState

    fun loadOrderDetail(orderId: Int) {
        _orderDetailState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getOrderDetail(orderId)
            result.fold(
                onSuccess = { order ->
                    _orderDetailState.postValue(UiState.Success(order))
                },
                onFailure = { error ->
                    _orderDetailState.postValue(UiState.Error(error.message ?: "Failed to load order detail"))
                }
            )
        }
    }

    fun claimOrder(orderId: Int) {
        _actionState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.claimOrder(orderId)
            result.fold(
                onSuccess = {
                    _actionState.postValue(UiState.Success("Order claimed! Start preparing."))
                    loadOrderDetail(orderId)
                },
                onFailure = { error ->
                    _actionState.postValue(UiState.Error(error.message ?: "Failed to claim order"))
                }
            )
        }
    }

    fun updateStatus(orderId: Int, newStatus: String) {
        _actionState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.updateDeliveryStatus(orderId, newStatus)
            result.fold(
                onSuccess = {
                    _actionState.postValue(UiState.Success("Status updated to $newStatus"))
                    loadOrderDetail(orderId)
                },
                onFailure = { error ->
                    _actionState.postValue(UiState.Error(error.message ?: "Failed to update status"))
                }
            )
        }
    }
}

class StaffOrderDetailViewModelFactory(private val repository: StaffRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StaffOrderDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StaffOrderDetailViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
