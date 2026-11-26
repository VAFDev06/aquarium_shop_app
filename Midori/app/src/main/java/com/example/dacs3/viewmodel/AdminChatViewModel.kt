package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.model.ChatDTO
import com.example.dacs3.network.SocketState
import com.example.dacs3.repository.ChatRepository
import kotlinx.coroutines.launch

class AdminChatViewModel(
    private val repository: ChatRepository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _chatHistory = MutableLiveData<List<ChatDTO>>()
    val chatHistory: LiveData<List<ChatDTO>> = _chatHistory

    val newMessage: LiveData<ChatDTO> = repository.newMessageLiveData
    val connectionState: LiveData<SocketState> = repository.connectionState
    val sentMessageResult = MutableLiveData<ChatDTO>()

    var currentAdminId: Int = 1
    private var currentTargetUserId: Int = -1

    init {
        currentAdminId = tokenManager.getUserId()
        if (currentAdminId <= 0) currentAdminId = 1
    }

    fun startChat(targetUserId: Int) {
        currentTargetUserId = targetUserId
        repository.connectWebSocket()
        repository.subscribeChatRoom(targetUserId, currentAdminId)
        loadHistory(targetUserId)
        markRead(targetUserId)
    }

    fun loadHistory(targetUserId: Int) {
        viewModelScope.launch {
            val result = repository.getAdminChatHistory(targetUserId)
            result.onSuccess {
                _chatHistory.postValue(it)
            }
        }
    }

    fun sendMessage(targetUserId: Int, message: String) {
        viewModelScope.launch {
            val result = repository.sendAdminMessage(targetUserId, message)
            result.onSuccess { chatDto ->
                sentMessageResult.postValue(chatDto)
            }
        }
    }

    fun markRead(targetUserId: Int) {
        viewModelScope.launch {
            repository.markAdminChatAsRead(targetUserId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (currentTargetUserId != -1) {
            repository.unsubscribeChatRoom(currentTargetUserId, currentAdminId)
        }
    }
}

class AdminChatViewModelFactory(
    private val repository: ChatRepository,
    private val tokenManager: TokenManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminChatViewModel(repository, tokenManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
