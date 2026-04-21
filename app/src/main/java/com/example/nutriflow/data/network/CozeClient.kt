package com.example.nutriflow.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object CozeClient {
    // 如果您使用的是国内版“扣子”，请使用 coze.cn；如果是海外版 Coze，请使用 coze.com
    private const val BASE_URL = "https://api.coze.cn/"
    // private const val BASE_URL = "https://api.coze.com/"

    // 实际项目中应放在 BuildConfig 或安全存储中
    // 这里使用占位符，请替换为您自己的 Coze PAT (Personal Access Token)
    private const val COZE_API_KEY = "pat_XwiYtBIbqz6Q2ppkCgH0oxeO6UnZTWIYbOIYJ1GIpUvaIxjA9SFiU6l7t55OOfik"

    // 您的 Bot ID
    const val BOT_ID = "7600818179983835162"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: CozeService = retrofit.create(CozeService::class.java)

    fun getAuthorizationHeader(): String {
        return "Bearer $COZE_API_KEY"
    }
}
