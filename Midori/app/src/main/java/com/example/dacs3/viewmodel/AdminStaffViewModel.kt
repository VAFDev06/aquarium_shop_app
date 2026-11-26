package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AdminStaffItem
import com.example.dacs3.repository.AdminRepository
import kotlinx.coroutines.launch

class AdminStaffViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _staffList = MutableLiveData<List<AdminStaffItem>>()
    val staffList: LiveData<List<AdminStaffItem>> get() = _staffList

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _actionMessage = MutableLiveData<String?>()
    val actionMessage: LiveData<String?> get() = _actionMessage

    fun loadStaff() {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.getAllStaff()
            _isLoading.value = false
            result.onSuccess { list ->
                _staffList.value = list
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to load staff"
            }
        }
    }

    fun createStaff(name: String, email: String, phone: String?, password: String?) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.createStaff(name, email, phone, password)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = "Staff account created successfully"
                loadStaff()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to create staff"
            }
        }
    }

    fun updateStaff(id: Int, name: String, phone: String?, status: Int, password: String?) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.updateStaff(id, name, phone, status, password)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = "Staff updated successfully"
                loadStaff()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to update staff"
            }
        }
    }

    fun deleteStaff(id: Int) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.deleteStaff(id)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = "Staff account removed/deactivated"
                loadStaff()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to delete staff"
            }
        }
    }

    fun toggleStaffStatus(staff: AdminStaffItem) {
        val newStatus = if (staff.status == 1) 0 else 1
        updateStaff(staff.id, staff.name, staff.numberPhone, newStatus, null)
    }
}

class AdminStaffViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminStaffViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminStaffViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
