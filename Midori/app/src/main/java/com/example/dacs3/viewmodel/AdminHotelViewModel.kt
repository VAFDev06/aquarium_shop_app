package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AdminHotelItem
import com.example.dacs3.repository.AdminRepository
import kotlinx.coroutines.launch

class AdminHotelViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _hotels = MutableLiveData<List<AdminHotelItem>>()
    val hotels: LiveData<List<AdminHotelItem>> get() = _hotels

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _actionMessage = MutableLiveData<String?>()
    val actionMessage: LiveData<String?> get() = _actionMessage

    fun loadHotels() {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.getAllHotels()
            _isLoading.value = false
            result.onSuccess { list ->
                _hotels.value = list
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to load hotels"
            }
        }
    }

    fun saveHotel(id: Int?, name: String, address: String?, phone: String?, description: String?, status: Int) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.saveHotel(id, name, address, phone, description, status)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = if (id != null && id > 0) "Hotel updated successfully" else "Hotel created successfully"
                loadHotels()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to save hotel"
            }
        }
    }

    fun deleteHotel(id: Int) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.deleteHotel(id)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = "Hotel deleted/deactivated successfully"
                loadHotels()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to delete hotel"
            }
        }
    }

    fun toggleHotelStatus(hotel: AdminHotelItem) {
        val newStatus = if (hotel.status == 1) 0 else 1
        saveHotel(hotel.id, hotel.name, hotel.address, hotel.phone, hotel.description, newStatus)
    }
}

class AdminHotelViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminHotelViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminHotelViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
