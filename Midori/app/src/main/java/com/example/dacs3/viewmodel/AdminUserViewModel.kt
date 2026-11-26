package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AdminUserItem
import com.example.dacs3.repository.AdminRepository
import kotlinx.coroutines.launch

class AdminUserViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _users = MutableLiveData<List<AdminUserItem>>()
    val users: LiveData<List<AdminUserItem>> get() = _users

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _actionMessage = MutableLiveData<String?>()
    val actionMessage: LiveData<String?> get() = _actionMessage

    fun loadUsers() {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.getAllUsers()
            _isLoading.value = false
            result.onSuccess { list ->
                _users.value = list
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to load users"
            }
        }
    }

    fun updateUser(id: Int, name: String, phone: String?, status: Int, password: String?) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.updateUser(id, name, phone, status, password)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = "User updated successfully"
                loadUsers()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to update user"
            }
        }
    }

    fun deleteUser(id: Int) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.deleteUser(id)
            _isLoading.value = false
            result.onSuccess {
                _actionMessage.value = "User deleted/deactivated successfully"
                loadUsers()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to delete user"
            }
        }
    }

    fun toggleUserStatus(user: AdminUserItem) {
        val newStatus = if (user.status == 1) 0 else 1
        updateUser(user.id, user.name, user.numberPhone, newStatus, null)
    }
}

class AdminUserViewModelFactory(private val repository: AdminRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminUserViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminUserViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
