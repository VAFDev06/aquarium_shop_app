package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.ChatDTO
import com.example.dacs3.network.SocketState
import com.example.dacs3.repository.ChatRepository
import kotlinx.coroutines.launch
import okhttp3.MultipartBody

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _chatHistory = MutableLiveData<List<ChatDTO>>()
    val chatHistory: LiveData<List<ChatDTO>> = _chatHistory

    val newMessage: LiveData<ChatDTO> = repository.newMessageLiveData
    val connectionState: LiveData<SocketState> = repository.connectionState
    val sentMessageResult = MutableLiveData<ChatDTO>()

    private val _defaultAdmin = MutableLiveData<Pair<Int, String>>()
    val defaultAdmin: LiveData<Pair<Int, String>> = _defaultAdmin

    fun initDefaultAdmin() {
        viewModelScope.launch {
            val adminInfo = repository.getDefaultAdmin()
            _defaultAdmin.postValue(adminInfo)
        }
    }

    fun loadHistory(adminId: Int) {
        viewModelScope.launch {
            try {
                val response = repository.getHistory(adminId)
                if (response.isSuccessful) {
                    _chatHistory.postValue(response.body() ?: emptyList())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun sendTextMessage(adminId: Int, message: String) {
        viewModelScope.launch {
            try {
                val response = repository.sendMessage(adminId, message)
                if (response.isSuccessful && response.body() != null) {
                    sentMessageResult.postValue(response.body())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun markMessagesAsRead(adminId: Int) {
        viewModelScope.launch {
            try {
                repository.markAsRead(adminId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun uploadAndSendImage(adminId: Int, imagePart: MultipartBody.Part) {
        viewModelScope.launch {
            try {
                val response = repository.uploadChatImage(imagePart)
                if (response.isSuccessful && response.body() != null) {
                    val baseResponse = response.body()!!
                    if (baseResponse.success) {
                        val fileName = baseResponse.message
                        val chatResponse = repository.sendMessage(adminId, fileName, "image")
                        if (chatResponse.isSuccessful && chatResponse.body() != null) {
                            sentMessageResult.postValue(chatResponse.body())
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private var subscribedUserId: Int = -1
    private var subscribedAdminId: Int = -1

    fun startRealtimeChat(myUserId: Int, adminId: Int) {
        subscribedUserId = myUserId
        subscribedAdminId = adminId
        repository.connectWebSocket()
        repository.subscribeChatRoom(myUserId, adminId)
    }

    override fun onCleared() {
        super.onCleared()
        if (subscribedUserId != -1 && subscribedAdminId != -1) {
            repository.unsubscribeChatRoom(subscribedUserId, subscribedAdminId)
        }
    }
}