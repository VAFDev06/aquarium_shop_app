package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AdminCategoryItem
import com.example.dacs3.model.AdminProductItem
import com.example.dacs3.repository.AdminRepository
import com.example.dacs3.util.UiState
import kotlinx.coroutines.launch
import java.io.File

class AdminProductViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _productsState = MutableLiveData<UiState<List<AdminProductItem>>>()
    val productsState: LiveData<UiState<List<AdminProductItem>>> = _productsState

    private val _categoriesState = MutableLiveData<UiState<List<AdminCategoryItem>>>()
    val categoriesState: LiveData<UiState<List<AdminCategoryItem>>> = _categoriesState

    private val _actionState = MutableLiveData<UiState<String>>()
    val actionState: LiveData<UiState<String>> = _actionState

    fun loadProducts() {
        _productsState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getAllProducts()
            result.fold(
                onSuccess = { _productsState.postValue(UiState.Success(it)) },
                onFailure = { _productsState.postValue(UiState.Error(it.message ?: "Failed to load products")) }
            )
        }
    }

    fun loadCategories() {
        viewModelScope.launch {
            val result = repository.getProductCategories()
            result.fold(
                onSuccess = { _categoriesState.postValue(UiState.Success(it)) },
                onFailure = { _categoriesState.postValue(UiState.Error(it.message ?: "Failed to load categories")) }
            )
        }
    }

    fun saveProduct(
        id: Int?,
        name: String,
        description: String,
        price: Double,
        quantity: Int,
        categoryId: Int,
        status: Int,
        imageFiles: List<File>? = null,
        existingImageUrls: List<String>? = null
    ) {
        _actionState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.saveProduct(id, name, description, price, quantity, categoryId, status, imageFiles, existingImageUrls)
            result.fold(
                onSuccess = {
                    _actionState.postValue(UiState.Success(if (id != null) "Product updated!" else "Product created!"))
                    loadProducts()
                },
                onFailure = {
                    _actionState.postValue(UiState.Error(it.message ?: "Failed to save product"))
                }
            )
        }
    }

    fun saveProduct(
        id: Int?,
        name: String,
        description: String,
        price: Double,
        quantity: Int,
        categoryId: Int,
        status: Int,
        imageFile: File?
    ) {
        saveProduct(
            id = id,
            name = name,
            description = description,
            price = price,
            quantity = quantity,
            categoryId = categoryId,
            status = status,
            imageFiles = if (imageFile != null) listOf(imageFile) else null
        )
    }

    fun deleteProduct(id: Int) {
        _actionState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.deleteProduct(id)
            result.fold(
                onSuccess = {
                    _actionState.postValue(UiState.Success("Product deleted or deactivated successfully"))
                    loadProducts()
                },
                onFailure = {
                    _actionState.postValue(UiState.Error(it.message ?: "Failed to delete product"))
                }
            )
        }
    }
}

class AdminProductViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminProductViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminProductViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
