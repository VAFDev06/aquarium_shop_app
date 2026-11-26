package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AdminCategoryItem
import com.example.dacs3.repository.AdminRepository
import kotlinx.coroutines.launch

class AdminCategoryViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _categories = MutableLiveData<List<AdminCategoryItem>>()
    val categories: LiveData<List<AdminCategoryItem>> get() = _categories

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _actionMessage = MutableLiveData<String?>()
    val actionMessage: LiveData<String?> get() = _actionMessage

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> get() = _errorMessage

    fun loadCategories() {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.getAllCategories()
            _isLoading.value = false
            result.onSuccess { list ->
                _categories.value = list
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Failed to load categories"
            }
        }
    }

    fun saveCategory(id: Int?, name: String, description: String?) {
        if (name.isBlank()) {
            _errorMessage.value = "Category name cannot be empty"
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.saveCategory(id, name, description)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = if (id != null && id > 0) {
                    "Category updated successfully"
                } else {
                    "Category created successfully"
                }
                loadCategories()
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Failed to save category"
            }
        }
    }

    fun deleteCategory(id: Int) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.deleteCategory(id)
            _isLoading.value = false
            result.onSuccess { msg ->
                _actionMessage.value = msg
                loadCategories()
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Failed to delete category"
            }
        }
    }
}

class AdminCategoryViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminCategoryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminCategoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
