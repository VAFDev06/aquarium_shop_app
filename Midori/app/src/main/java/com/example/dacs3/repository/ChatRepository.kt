package com.example.dacs3.repository

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.dacs3.Token.TokenManager
import com.example.dacs3.api.ApiService
import com.example.dacs3.model.ChatDTO
import com.example.dacs3.model.ConversationItem
import com.example.dacs3.network.SocketManager
import com.example.dacs3.network.SocketState
import com.google.gson.Gson
import okhttp3.MultipartBody

class ChatRepository(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) {
    val newMessageLiveData = MutableLiveData<ChatDTO>()
    val adminConversationUpdateLiveData = MutableLiveData<ChatDTO>()
    val connectionState: LiveData<SocketState> = SocketManager.connectionState

    suspend fun getDefaultAdmin(): Pair<Int, String> {
        return try {
            val response = apiService.getDefaultAdmin()
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val adminId = (body["adminId"] as? Number)?.toInt() ?: 1
                val adminName = (body["name"] as? String) ?: "Resort Admin"
                Pair(adminId, adminName)
            } else {
                Pair(1, "Resort Admin")
            }
        } catch (e: Exception) {
            Log.e("ChatRepository", "Failed to fetch default admin, fallback to id=1: ${e.message}")
            Pair(1, "Resort Admin")
        }
    }

    // --- User Chat REST ---
    suspend fun getHistory(adminId: Int) = apiService.getChatHistory(adminId)

    suspend fun sendMessage(adminId: Int, message: String, type: String = "text"): retrofit2.Response<ChatDTO> {
        val payload = HashMap<String, Any>()
        payload["adminId"] = adminId
        payload["message"] = message
        payload["messageType"] = type
        return apiService.sendMessage(payload)
    }

    suspend fun markAsRead(adminId: Int) = apiService.markChatAsRead(adminId)

    suspend fun uploadChatImage(imagePart: MultipartBody.Part) = apiService.uploadChatImage(imagePart)

    // --- Admin Chat REST ---
    suspend fun getAdminConversations(): Result<List<ConversationItem>> {
        return try {
            val response = apiService.getAdminConversations()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to fetch conversations: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAdminChatHistory(userId: Int): Result<List<ChatDTO>> {
        return try {
            val response = apiService.getAdminChatHistory(userId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to load chat history: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendAdminMessage(userId: Int, message: String, type: String = "text"): Result<ChatDTO> {
        return try {
            val payload = HashMap<String, Any>()
            payload["userId"] = userId
            payload["message"] = message
            payload["messageType"] = type
            val response = apiService.sendAdminMessage(payload)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to send message: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAdminChatAsRead(userId: Int) {
        try {
            apiService.markAdminChatAsRead(userId)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error marking read: ${e.message}")
        }
    }

    // --- WebSocket Logic via SocketManager ---
    fun connectWebSocket() {
        val token = tokenManager.getAccessToken()
        SocketManager.connect(token)
    }

    fun subscribeChatRoom(userId: Int, adminId: Int) {
        val topic = "/topic/chat/${userId}_${adminId}"
        val userTopic = "/topic/chat/${userId}"
        val onMessage: (String) -> Unit = { payload ->
            try {
                val newMsg = Gson().fromJson(payload, ChatDTO::class.java)
                newMessageLiveData.postValue(newMsg)
            } catch (e: Exception) {
                Log.e("ChatRepository", "Error parsing socket message: ${e.message}")
            }
        }
        SocketManager.subscribe(topic, onMessage)
        SocketManager.subscribe(userTopic, onMessage)
    }

    fun unsubscribeChatRoom(userId: Int, adminId: Int) {
        val topic = "/topic/chat/${userId}_${adminId}"
        val userTopic = "/topic/chat/${userId}"
        SocketManager.unsubscribe(topic)
        SocketManager.unsubscribe(userTopic)
    }

    fun subscribeAdminConversations() {
        val topic = "/topic/admin/conversations"
        SocketManager.subscribe(topic) { payload ->
            try {
                val msg = Gson().fromJson(payload, ChatDTO::class.java)
                adminConversationUpdateLiveData.postValue(msg)
            } catch (e: Exception) {
                Log.e("ChatRepository", "Error parsing conversation update: ${e.message}")
            }
        }
    }

    fun unsubscribeAdminConversations() {
        SocketManager.unsubscribe("/topic/admin/conversations")
    }

    fun disconnectWebSocket() {
        SocketManager.disconnect()
    }
}