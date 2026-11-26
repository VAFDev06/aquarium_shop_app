package com.example.dacs3.model

data class AIChatRequest(val message: String, val language: String = "en")

data class AIChatResponse(val reply: String)

// Class này dùng để vẽ lên màn hình chat (Biết được ai là người gửi)
data class AIMessageModel(
    val id: String = System.currentTimeMillis().toString(),
    val text: String,
    val isUser: Boolean,
    val isTyping: Boolean = false
)