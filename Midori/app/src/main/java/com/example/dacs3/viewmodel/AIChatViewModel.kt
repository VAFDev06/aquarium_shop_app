package com.example.dacs3.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dacs3.model.AIMessageModel
import com.example.dacs3.repository.AIChatRepository
import kotlinx.coroutines.launch

class AIChatViewModel(
    private val repository: AIChatRepository
) : ViewModel() {

    private val _messages = MutableLiveData<List<AIMessageModel>>(emptyList())
    val messages: LiveData<List<AIMessageModel>> get() = _messages

    var currentLanguage: String = "en" // Set by the Fragment/Activity

    init {
        val welcomeMsg = AIMessageModel(
            text = "Hello! I'm the AI assistant of Midori Convenience Store. How can I help you today?",
            isUser = false
        )
        _messages.value = listOf(welcomeMsg)
    }

    fun sendMessage(userText: String) {
        val currentList = _messages.value?.toMutableList() ?: mutableListOf()
        currentList.add(AIMessageModel(text = userText, isUser = true))
        val typingMsg = AIMessageModel(text = "Thinking...", isUser = false, isTyping = true)
        currentList.add(typingMsg)
        _messages.value = currentList

        viewModelScope.launch {
            try {
                val response = repository.askAI(userText, currentLanguage)
                val updatedList = _messages.value?.toMutableList() ?: mutableListOf()
                updatedList.removeAll { it.isTyping }

                if (response.isSuccessful && response.body() != null) {
                    updatedList.add(AIMessageModel(text = response.body()!!.reply, isUser = false))
                } else {
                    updatedList.add(AIMessageModel(text = "Sorry, the connection to the AI is currently unavailable :(", isUser = false))
                }
                _messages.postValue(updatedList)
            } catch (e: Exception) {
                val updatedList = _messages.value?.toMutableList() ?: mutableListOf()
                updatedList.removeAll { it.isTyping }
                updatedList.add(AIMessageModel(text = "Network error: Unable to connect to the AI.", isUser = false))
                _messages.postValue(updatedList)
            }
        }
    }
}

class AIChatViewModelFactory(private val repository: AIChatRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AIChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AIChatViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}