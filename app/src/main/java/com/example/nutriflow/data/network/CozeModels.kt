package com.example.nutriflow.data.network

import com.google.gson.annotations.SerializedName

data class CozeChatRequest(
    @SerializedName("bot_id") val botId: String,
    @SerializedName("user") val userId: String,
    @SerializedName("query") val query: String,
    @SerializedName("stream") val stream: Boolean = false,
    @SerializedName("conversation_id") val conversationId: String? = null
)

data class CozeChatResponse(
    @SerializedName("messages") val messages: List<CozeMessage>?,
    @SerializedName("conversation_id") val conversationId: String?,
    @SerializedName("code") val code: Int,
    @SerializedName("msg") val msg: String?
)

data class CozeMessage(
    @SerializedName("role") val role: String, // "assistant" or "user"
    @SerializedName("type") val type: String, // "answer", "follow_up", etc.
    @SerializedName("content") val content: String,
    @SerializedName("content_type") val contentType: String // "text"
)
