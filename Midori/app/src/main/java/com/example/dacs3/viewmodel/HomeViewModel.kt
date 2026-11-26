package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.ProductHomeDTO
import com.example.dacs3.repository.ProductRepository
import kotlinx.coroutines.launch

class HomeViewModel (private val repository: ProductRepository) : ViewModel() {

    private val _products = MutableLiveData<List<ProductHomeDTO>>()
    val products: LiveData<List<ProductHomeDTO>> get() = _products

    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> get() = _errorMessage

    private var originnalProductList = listOf<ProductHomeDTO>()

    private val _unreadCount = MutableLiveData<Int>()
    val unreadCount: LiveData<Int> get() = _unreadCount

    private val _cartCount = MutableLiveData<Int>()
    val cartCount: LiveData<Int> get() = _cartCount

    var currentCategoryId: Int = -1
    var currentSearchQuery: String = ""
    var minRating: Double = 0.0
    var maxRating: Double = 5.0
    var minPrice: Int = 0
    var maxPrice: Int = Int.MAX_VALUE

    fun fetchProducts() {
        viewModelScope.launch {
            try {
                val response = repository.getProducts()
                if (response.isSuccessful) {
                    val list = response.body() ?: emptyList()
                    originnalProductList = list
                    executeFiltering()
                } else {
                    _errorMessage.postValue("Lỗi máy chủ: ${response.code()}")
                }
            } catch (e: Exception) {
                _errorMessage.postValue("Lỗi kết nối: ${e.message}")
            }
        }
    }

    fun filterByCategory(categoryId: Int) {
        currentCategoryId = categoryId
        executeFiltering()
    }

    fun searchProducts(query: String) {
        currentSearchQuery = query
        executeFiltering()
    }

    fun applyAdvancedFilters(minR: Double, maxR: Double, minP: Int, maxP: Int) {
        this.minRating = minR
        this.maxRating = maxR
        this.minPrice = minP
        this.maxPrice = maxP
        executeFiltering()
    }

    fun resetFilters() {
        currentCategoryId = -1
        currentSearchQuery = ""
        minRating = 0.0
        maxRating = 5.0
        minPrice = 0
        maxPrice = Int.MAX_VALUE
        executeFiltering()
    }

    private fun executeFiltering() {
        var filteredList = originnalProductList

        if (currentCategoryId != -1) {
            filteredList = filteredList.filter { it.categoryId == currentCategoryId }
        }

        if (currentSearchQuery.isNotBlank()) {
            filteredList = filteredList.filter {
                it.name.contains(currentSearchQuery, ignoreCase = true) ||
                (it.description != null && it.description.contains(currentSearchQuery, ignoreCase = true))
            }
        }

        filteredList = filteredList.filter { it.averageRating in minRating..maxRating }

        filteredList = filteredList.filter { it.price in minPrice..maxPrice }

        _products.postValue(filteredList)
    }

    fun fetchUnreadCount() {
        viewModelScope.launch {
            try {
                val response = repository.getUnreadMessageCount()
                if (response.isSuccessful) {
                    val count = response.body() ?: 0
                    _unreadCount.postValue(count)
                } else {
                    _unreadCount.postValue(0)
                }
            } catch (e: Exception) {
                _unreadCount.postValue(0)
            }
        }
    }

    fun fetchCartCount() {
        viewModelScope.launch {
            try {
                val response = repository.getMyCart()
                if (response.isSuccessful) {
                    val totalQty = response.body()?.sumOf { it.quantity } ?: 0
                    _cartCount.postValue(totalQty)
                } else {
                    _cartCount.postValue(0)
                }
            } catch (e: Exception) {
                _cartCount.postValue(0)
            }
        }
    }
}