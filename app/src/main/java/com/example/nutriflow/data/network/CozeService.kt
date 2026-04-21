package com.example.nutriflow.data.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface CozeService {
    @POST("open_api/v2/chat")
    suspend fun chat(
        @Header("Authorization") authorization: String,
        @Body request: CozeChatRequest
    ): Response<CozeChatResponse>
}
