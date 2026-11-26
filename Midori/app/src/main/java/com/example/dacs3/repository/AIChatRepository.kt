package com.example.dacs3.repository

import com.example.dacs3.api.ApiService
import com.example.dacs3.model.AIChatRequest

class AIChatRepository(private val apiService: ApiService) {
    suspend fun askAI(message: String, language: String = "en") =
        apiService.askAIBot(AIChatRequest(message, language))
}