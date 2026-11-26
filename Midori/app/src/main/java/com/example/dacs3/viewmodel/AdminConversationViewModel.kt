package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.ConversationItem
import com.example.dacs3.repository.ChatRepository
import com.example.dacs3.util.UiState
import kotlinx.coroutines.launch

class AdminConversationViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _conversationsState = MutableLiveData<UiState<List<ConversationItem>>>()
    val conversationsState: LiveData<UiState<List<ConversationItem>>> = _conversationsState

    val conversationUpdate: LiveData<com.example.dacs3.model.ChatDTO> = repository.adminConversationUpdateLiveData

    init {
        repository.connectWebSocket()
        repository.subscribeAdminConversations()
    }

    fun loadConversations() {
        _conversationsState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getAdminConversations()
            result.fold(
                onSuccess = { list ->
                    _conversationsState.postValue(UiState.Success(list))
                },
                onFailure = { error ->
                    _conversationsState.postValue(UiState.Error(error.message ?: "Failed to load conversations"))
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.unsubscribeAdminConversations()
    }
}

class AdminConversationViewModelFactory(private val repository: ChatRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminConversationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminConversationViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
