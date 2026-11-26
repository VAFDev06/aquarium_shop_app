package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.PeriodRevenueItem
import com.example.dacs3.model.TopProductItem
import com.example.dacs3.repository.AdminRepository
import kotlinx.coroutines.launch

class AdminStatisticsViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _revenueList = MutableLiveData<List<PeriodRevenueItem>>()
    val revenueList: LiveData<List<PeriodRevenueItem>> get() = _revenueList

    private val _topProducts = MutableLiveData<List<TopProductItem>>()
    val topProducts: LiveData<List<TopProductItem>> get() = _topProducts

    private val _totalRevenue = MutableLiveData<Double>()
    val totalRevenue: LiveData<Double> get() = _totalRevenue

    private val _totalOrders = MutableLiveData<Int>()
    val totalOrders: LiveData<Int> get() = _totalOrders

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> get() = _errorMessage

    private var currentPeriod: String = "daily"

    fun setPeriod(period: String) {
        currentPeriod = period
        loadStatistics()
    }

    fun loadStatistics() {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            val revenueResult = repository.getRevenueByPeriod(period = currentPeriod)
            val productsResult = repository.getTopProducts()

            _isLoading.value = false

            revenueResult.onSuccess { list ->
                _revenueList.value = list
                var sumRevenue = 0.0
                var sumOrders = 0
                for (item in list) {
                    sumRevenue += item.revenue
                    sumOrders += item.orderCount
                }
                _totalRevenue.value = sumRevenue
                _totalOrders.value = sumOrders
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Failed to load revenue"
            }

            productsResult.onSuccess { list ->
                _topProducts.value = list
            }
        }
    }
}

class AdminStatisticsViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminStatisticsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminStatisticsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
