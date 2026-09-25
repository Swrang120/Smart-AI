package com.example.data.network

interface AiProvider {
    suspend fun generateEmpatheticResponse(request: AiRequest): AiResult
}
