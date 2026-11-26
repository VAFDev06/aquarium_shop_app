package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AdminOverviewData
import com.example.dacs3.repository.AdminRepository
import kotlinx.coroutines.launch

class AdminDashboardViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _overview = MutableLiveData<AdminOverviewData>()
    val overview: LiveData<AdminOverviewData> get() = _overview

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> get() = _errorMessage

    fun loadOverview(timeRange: String? = null) {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            val result = repository.getOverview(timeRange = timeRange)
            _isLoading.value = false
            result.onSuccess { data ->
                _overview.value = data
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Failed to load overview data"
            }
        }
    }
}

class AdminDashboardViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminDashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminDashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
