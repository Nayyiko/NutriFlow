package com.example.nutriflow.network

import com.example.nutriflow.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/**
 * 通义千问 API 配置
 */
object QwenClient {

    private const val BASE_URL = "https://dashscope.aliyuncs.com/api/v1/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val headerInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .addHeader("Authorization", "Bearer ${BuildConfig.QWEN_API_KEY}")
            .addHeader("Content-Type", "application/json")
            .build()
        chain.proceed(request)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(headerInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: QwenApiService = retrofit.create(QwenApiService::class.java)
}

interface QwenApiService {
    @POST("services/aigc/text-generation/generation")
    suspend fun chat(@Body request: QwenChatRequest): Response<QwenChatResponse>

    @POST("services/aigc/multimodal-generation/generation")
    suspend fun multimodalChat(@Body request: QwenMultimodalRequest): Response<QwenChatResponse>
}

object QwenHelper {

    suspend fun detectFoodIngredients(base64Image: String): String? {
        return try {
            val request = QwenMultimodalRequest(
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
                                    text = """请识别图片中的所有食材，并返回它们的边界框和分类。以JSON数组格式回复，格式为: [{"name":"食材名称","confidence":0.95,"category":"蔬菜","ymin":100,"xmin":100,"ymax":250,"xmax":250}]。

分类必须是以下之一：蔬菜、水果、肉蛋、海鲜、乳制品、谷物、调料、甜品、饮品、其他。

坐标请使用0-1000之间的标准化数值。注意：ymin和xmin是左上角，ymax和xmax是右下角。只返回JSON数组，不要其他解释文字。"""
                                )
                            )
                        )
                    )
                ),
                parameters = QwenParameters(
                    temperature = 0.1f,
                    max_tokens = 1000
                )
            )

            val response = QwenClient.apiService.multimodalChat(request)
            if (response.isSuccessful) {
                // 提取返回的内容
                response.body()?.output?.choices?.firstOrNull()?.message?.content?.firstOrNull()?.text
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun generateRecipes(ingredients: List<String>): String? {
        return try {
            val ingredientList = ingredients.joinToString("、")
            val request = QwenChatRequest(
                model = "qwen-turbo",
                input = QwenInput(
                    messages = listOf(
                        QwenMessage(
                            role = "system",
                            content = "你是一位专业的中餐厨师，擅长根据现有食材创作美味健康的菜谱。"
                        ),
                        QwenMessage(
                            role = "user",
                            content = "我有这些食材：$ingredientList。请为我推荐2-3个菜谱，以JSON格式回复，格式为: [{\"name\":\"菜名\",\"description\":\"简短描述\",\"cookingTime\":15,\"difficulty\":\"easy\",\"calories\":350}]。只返回JSON数组，不要其他说明。"
                        )
                    )
                ),
                parameters = QwenParameters(
                    temperature = 0.8f,
                    max_tokens = 1000
                )
            )

            val response = QwenClient.apiService.chat(request)
            if (response.isSuccessful) {
                response.body()?.output?.choices?.firstOrNull()?.message?.content?.firstOrNull()?.text
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

data class QwenChatRequest(
    val model: String = "qwen-turbo",
    val input: QwenInput,
    val parameters: QwenParameters = QwenParameters()
)

data class QwenInput(
    val messages: List<QwenMessage>
)

data class QwenMessage(
    val role: String,
    val content: Any
)

data class QwenMessageContent(
    val type: String? = null,
    val text: String? = null,
    val image: String? = null
)

data class QwenParameters(
    val result_format: String = "message",
    val temperature: Float = 0.7f,
    val max_tokens: Int = 1500
)

data class QwenMultimodalRequest(
    val model: String = "qwen-vl-plus",
    val input: QwenInput,
    val parameters: QwenParameters = QwenParameters()
)

data class QwenChatResponse(
    val output: QwenOutput,
    val usage: QwenUsage?,
    val request_id: String?
)

data class QwenOutput(
    val text: String?,
    val finish_reason: String?,
    val choices: List<QwenChoice>?
)

data class QwenChoice(
    val finish_reason: String?,
    val message: QwenResponseMessage?
)

data class QwenResponseMessage(
    val role: String?,
    val content: List<QwenMessageContent>?
)

data class QwenUsage(
    val input_tokens: Int?,
    val output_tokens: Int?,
    val total_tokens: Int?
)
