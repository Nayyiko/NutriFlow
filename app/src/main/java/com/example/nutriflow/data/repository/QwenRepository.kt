package com.example.nutriflow.data.repository

import android.graphics.Bitmap
import android.util.Base64
import com.example.nutriflow.network.QwenClient
import com.example.nutriflow.network.QwenApiService
import com.example.nutriflow.network.QwenChatRequest
import com.example.nutriflow.network.QwenMessage
import com.example.nutriflow.network.QwenMessageContent
import com.example.nutriflow.network.QwenInput
import com.example.nutriflow.network.QwenParameters
import com.example.nutriflow.network.QwenChatResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Qwen AI 仓储 - 处理所有AI相关的功能
 */
class QwenRepository {

    private val apiService: QwenApiService = QwenClient.apiService

    // ==================== 文本对话 ====================

    /**
     * 发送聊天消息
     */
    suspend fun chat(
        message: String,
        systemPrompt: String = "你是NutriFlow膳流智控的AI助手，专注于帮助用户管理食材库存、推荐食谱、减少食物浪费。请用简洁友好的中文回复。"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val request = QwenChatRequest(
                model = "qwen-turbo",
                input = QwenInput(
                    messages = listOf(
                        QwenMessage(role = "system", content = systemPrompt),
                        QwenMessage(role = "user", content = message)
                    )
                ),
                parameters = QwenParameters(
                    temperature = 0.7f,
                    max_tokens = 1024
                )
            )

            val response = apiService.chat(request)
            if (response.isSuccessful && response.body() != null) {
                val content = extractTextFromResponse(response.body()) ?: "抱歉，我无法理解您的问题。"
                Result.success(content)
            } else {
                val error = response.errorBody()?.string() ?: "AI请求失败"
                Result.failure(Exception(error))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== 食材识别 ====================

    /**
     * 使用多模态模型识别图片中的食材
     */
    suspend fun recognizeFoodItems(imageBitmap: Bitmap): Result<List<RecognizedFood>> =
        withContext(Dispatchers.IO) {
            try {
                // 将 Bitmap 转换为 Base64
                val base64Image = bitmapToBase64(imageBitmap)

                val request = QwenChatRequest(
                    model = "qwen-vl-plus",
                    input = QwenInput(
                        messages = listOf(
                            QwenMessage(
                                role = "user",
                                content = listOf(
                                    QwenMessageContent(
                                        type = "image",
                                        image = "data:image/jpeg;base64,$base64Image"
                                    ),
                                    QwenMessageContent(
                                        type = "text",
                                        text = """请识别这张图片中的食材。对于每个识别到的食材，请提供：
1. 食材名称
2. 识别置信度（0-100的百分比）
3. 食材类别（蔬菜/水果/肉类/海鲜/乳制品/调料/其他）
4. 建议保质期（天数）

请以JSON数组格式返回，例如：
[{"name":"西红柿","confidence":95,"category":"蔬菜","shelfLife":7}]

只返回JSON数组，不要其他文字。"""
                                    )
                                )
                            )
                        )
                    ),
                    parameters = QwenParameters(
                        temperature = 0.3f,
                        max_tokens = 2048
                    )
                )

                val response = apiService.chat(request)
                if (response.isSuccessful && response.body() != null) {
                    val content = extractTextFromResponse(response.body()) ?: "[]"
                    val foods = parseRecognizedFoods(content)
                    Result.success(foods)
                } else {
                    Result.failure(Exception("食材识别失败"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // ==================== 智能配菜推荐 ====================

    /**
     * 根据库存食材推荐食谱
     */
    suspend fun recommendRecipes(
        availableIngredients: List<String>,
        expiringIngredients: List<String> = emptyList(),
        preferences: String = ""
    ): Result<List<RecipeRecommendation>> = withContext(Dispatchers.IO) {
        try {
            val prompt = buildString {
                append("我有以下食材：${availableIngredients.joinToString("、")}")

                if (expiringIngredients.isNotEmpty()) {
                    append("\n\n其中以下食材即将过期，请优先使用：${expiringIngredients.joinToString("、")}")
                }

                if (preferences.isNotEmpty()) {
                    append("\n\n饮食偏好：$preferences")
                }

                append("""

请推荐3-5道适合的菜谱。对于每道菜，请提供：
1. 菜名
2. 简短描述（20字以内）
3. 烹饪时间（分钟）
4. 难度（简单/中等/困难）
5. 所需食材列表
6. 详细烹饪步骤列表（每步包含内容描述）
7. 是否能用完即将过期的食材（是/否）

请以JSON数组格式返回：
[{"name":"菜名","description":"描述","cookingTime":15,"difficulty":"简单","ingredients":["食材1","食材2"],"steps":["步骤1描述","步骤2描述"],"usesExpiring":true}]

只返回JSON数组。""")
            }

            val request = QwenChatRequest(
                model = "qwen-plus",
                input = QwenInput(
                    messages = listOf(
                        QwenMessage(
                            role = "system",
                            content = "你是专业的家庭料理顾问，擅长根据现有食材推荐美味、健康、易做的菜谱。优先推荐能减少食物浪费的方案。"
                        ),
                        QwenMessage(role = "user", content = prompt)
                    )
                ),
                parameters = QwenParameters(
                    temperature = 0.8f,
                    max_tokens = 2048
                )
            )

            val response = apiService.chat(request)
            if (response.isSuccessful && response.body() != null) {
                val content = extractTextFromResponse(response.body()) ?: "[]"
                val recommendations = parseRecipeRecommendations(content)
                Result.success(recommendations)
            } else {
                Result.failure(Exception("获取推荐失败"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== 智能购物建议 ====================

    /**
     * 根据用户习惯生成购物建议
     */
    suspend fun generateShoppingSuggestions(
        currentInventory: List<String>,
        recentRecipes: List<String>,
        usageHistory: String = ""
    ): Result<List<ShoppingSuggestion>> = withContext(Dispatchers.IO) {
        try {
            val prompt = buildString {
                append("当前库存：${currentInventory.joinToString("、")}")
                append("\n最近烹饪的菜谱：${recentRecipes.joinToString("、")}")
                if (usageHistory.isNotEmpty()) {
                    append("\n使用习惯：$usageHistory")
                }
                append("""

请分析并推荐需要补充的食材。对于每个建议，提供：
1. 食材名称
2. 推荐理由（简短）
3. 优先级（高/中/低）

以JSON数组格式返回：
[{"name":"食材名","reason":"推荐理由","priority":"高"}]

只返回JSON数组。""")
            }

            val request = QwenChatRequest(
                model = "qwen-turbo",
                input = QwenInput(
                    messages = listOf(
                        QwenMessage(
                            role = "system",
                            content = "你是智能购物助手，帮助用户合理规划采购，避免重复购买和浪费。"
                        ),
                        QwenMessage(role = "user", content = prompt)
                    )
                ),
                parameters = QwenParameters(
                    temperature = 0.6f,
                    max_tokens = 1024
                )
            )

            val response = apiService.chat(request)
            if (response.isSuccessful && response.body() != null) {
                val content = extractTextFromResponse(response.body()) ?: "[]"
                val suggestions = parseShoppingSuggestions(content)
                Result.success(suggestions)
            } else {
                Result.failure(Exception("获取购物建议失败"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== 辅助函数 ====================

    private fun extractTextFromResponse(response: QwenChatResponse?): String? {
        if (response == null) return null
        
        // 尝试从不同的输出结构中获取文本
        return response.output.text 
            ?: response.output.choices?.firstOrNull()?.message?.content?.firstOrNull()?.text
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    private fun parseRecognizedFoods(json: String): List<RecognizedFood> {
        return try {
            // 提取JSON数组部分
            val jsonArray = extractJsonArray(json)
            val gson = com.google.gson.Gson()
            gson.fromJson(jsonArray, Array<RecognizedFood>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseRecipeRecommendations(json: String): List<RecipeRecommendation> {
        return try {
            val jsonArray = extractJsonArray(json)
            val gson = com.google.gson.Gson()
            gson.fromJson(jsonArray, Array<RecipeRecommendation>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseShoppingSuggestions(json: String): List<ShoppingSuggestion> {
        return try {
            val jsonArray = extractJsonArray(json)
            val gson = com.google.gson.Gson()
            gson.fromJson(jsonArray, Array<ShoppingSuggestion>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun extractJsonArray(text: String): String {
        val start = text.indexOf('[')
        val end = text.lastIndexOf(']')
        return if (start >= 0 && end > start) {
            text.substring(start, end + 1)
        } else {
            "[]"
        }
    }
}

// ==================== AI响应数据模型 ====================

data class RecognizedFood(
    val name: String = "",
    val confidence: Int = 0,
    val category: String = "",
    val shelfLife: Int = 7
)

data class RecipeRecommendation(
    val name: String = "",
    val description: String = "",
    val cookingTime: Int = 0,
    val difficulty: String = "简单",
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val usesExpiring: Boolean = false
)

data class ShoppingSuggestion(
    val name: String = "",
    val reason: String = "",
    val priority: String = "中"
)
