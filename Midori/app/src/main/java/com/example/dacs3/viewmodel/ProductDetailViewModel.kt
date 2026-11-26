package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.ReviewDTO
import com.example.dacs3.model.productDetailDTO
import com.example.dacs3.repository.ProductDetailRepository
import kotlinx.coroutines.launch

class ProductDetailViewModel(private val repository: ProductDetailRepository) : ViewModel() {
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _productDetail = MutableLiveData<productDetailDTO?>()
    val productDetail: LiveData<productDetailDTO?> get() = _productDetail

    private val _reviews = MutableLiveData<List<ReviewDTO?>>()
    val review: LiveData<List<ReviewDTO?>> get() = _reviews

    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> get() = _errorMessage

    private val _addToCartResult = MutableLiveData<Result<String>>()
    val addToCartResult: LiveData<Result<String>> get() = _addToCartResult

    private val _cartCount = MutableLiveData<Int>()
    val cartCount: LiveData<Int> get() = _cartCount

    fun fetchProductData(productId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val detailResponse = repository.getProductDetail(productId)
                val reviewsResponse = repository.getProductReviews(productId)

                if (detailResponse.isSuccessful) {
                    _productDetail.value = detailResponse.body()
                } else {
                    _errorMessage.value = "Server error: ${detailResponse.code()}"
                }

                if (reviewsResponse.isSuccessful) {
                    _reviews.value = reviewsResponse.body()
                } else {
                    _errorMessage.value = "Server error: ${reviewsResponse.code()}"
                }

            } catch (e: Exception) {
                _errorMessage.value = "Connection error: ${e.message}"
            } finally {
                _isLoading.value = false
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

    fun addToCart(productId: Int, quantity: Int) {
        viewModelScope.launch {
            try {
                val response = repository.addToCart(productId, quantity)
                if (response.isSuccessful) {
                    _addToCartResult.postValue(Result.success("Added to cart!"))
                    fetchCartCount()
                } else {
                    val err = response.errorBody()?.string() ?: "Failed to add to cart"
                    _addToCartResult.postValue(Result.failure(Exception(err)))
                }
            } catch (e: Exception) {
                _addToCartResult.postValue(Result.failure(e))
            }
        }
    }
}