package com.example.nutriflow.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 百度AI开放平台 - 图像识别助手
 * 使用通用物体和场景识别及菜品识别
 */
object BaiduAiHelper {
    
    private const val TAG = "BaiduAiHelper"
    
    // API 密钥 (用户提供)
    private const val API_KEY = "rd7zoi3n0vXJ4joVlLGWxHZH"
    private const val SECRET_KEY = "BAYx5X6CiSg4BKPeRv49YbOTS234L5hp"
    
    // 百度AI API URLs
    private const val TOKEN_URL = "https://aip.baidubce.com/oauth/2.0/token"
    private const val DISH_DETECT_URL = "https://aip.baidubce.com/rest/2.0/image-classify/v2/dish"
    private const val INGREDIENT_URL = "https://aip.baidubce.com/rest/2.0/image-classify/v1/classify/ingredient"
    private const val ADVANCED_GENERAL_URL = "https://aip.baidubce.com/rest/2.0/image-classify/v2/advanced_general"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private var accessToken: String? = null
    private var tokenExpireTime: Long = 0
    
    /**
     * 获取百度AI访问令牌
     */
    private suspend fun getAccessToken(): String? = withContext(Dispatchers.IO) {
        // 检查缓存的token是否有效
        if (accessToken != null && System.currentTimeMillis() < tokenExpireTime) {
            return@withContext accessToken
        }
        
        try {
            val formBody = FormBody.Builder()
                .add("grant_type", "client_credentials")
                .add("client_id", API_KEY)
                .add("client_secret", SECRET_KEY)
                .build()
            
            val request = Request.Builder()
                .url(TOKEN_URL)
                .post(formBody)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                val json = JSONObject(responseBody)
                accessToken = json.getString("access_token")
                val expiresIn = json.getLong("expires_in")
                tokenExpireTime = System.currentTimeMillis() + (expiresIn - 60) * 1000
                Log.d(TAG, "获取百度AI Token成功")
                return@withContext accessToken
            }
        } catch (e: Exception) {
            Log.e(TAG, "获取Token失败: ${e.message}")
            e.printStackTrace()
        }
        return@withContext null
    }
    
    /**
     * 识别食材图片
     * @param base64Image Base64编码的图片
     * @return 识别到的食材列表 [(名称, 置信度)]
     */
    suspend fun detectIngredients(base64Image: String): List<Pair<String, Float>> = withContext(Dispatchers.IO) {
        val results = mutableListOf<Pair<String, Float>>()
        
        try {
            val token = getAccessToken() ?: return@withContext results
            
            // 使用通用物体识别
            val formBody = FormBody.Builder()
                .add("image", base64Image)
                .add("baike_num", "0")
                .build()
            
            val request = Request.Builder()
                .url("$ADVANCED_GENERAL_URL?access_token=$token")
                .post(formBody)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                Log.d(TAG, "百度AI响应: $responseBody")
                val json = JSONObject(responseBody)
                
                if (json.has("result")) {
                    val resultArray = json.getJSONArray("result")
                    for (i in 0 until resultArray.length()) {
                        val item = resultArray.getJSONObject(i)
                        val keyword = item.getString("keyword")
                        val score = item.getDouble("score").toFloat()
                        
                        // 过滤食材相关关键词
                        if (isFoodRelated(keyword) && score > 0.3f) {
                            results.add(Pair(keyword, score))
                        }
                    }
                }
            }
            
            // 如果通用识别结果不足，尝试菜品识别
            if (results.size < 2) {
                val dishResults = detectDish(base64Image, token)
                results.addAll(dishResults)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "图像识别失败: ${e.message}")
            e.printStackTrace()
        }
        
        return@withContext results.distinctBy { it.first }.take(10)
    }
    
    /**
     * 菜品识别
     */
    private suspend fun detectDish(base64Image: String, token: String): List<Pair<String, Float>> = withContext(Dispatchers.IO) {
        val results = mutableListOf<Pair<String, Float>>()
        
        try {
            val formBody = FormBody.Builder()
                .add("image", base64Image)
                .add("top_num", "5")
                .add("baike_num", "0")
                .build()
            
            val request = Request.Builder()
                .url("$DISH_DETECT_URL?access_token=$token")
                .post(formBody)
                .build()
            
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            
            if (response.isSuccessful && responseBody != null) {
                val json = JSONObject(responseBody)
                
                if (json.has("result")) {
                    val resultArray = json.getJSONArray("result")
                    for (i in 0 until resultArray.length()) {
                        val item = resultArray.getJSONObject(i)
                        val name = item.getString("name")
                        val probability = item.getDouble("probability").toFloat()
                        
                        if (probability > 0.1f) {
                            results.add(Pair(name, probability))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "菜品识别失败: ${e.message}")
        }
        
        return@withContext results
    }
    
    /**
     * 判断关键词是否与食物相关
     */
    private fun isFoodRelated(keyword: String): Boolean {
        val foodKeywords = listOf(
            "蔬菜", "水果", "肉", "鱼", "蛋", "奶", "豆", "米", "面", "粉",
            "菜", "瓜", "果", "葱", "姜", "蒜", "椒", "茄", "豆腐", "萝卜",
            "白菜", "青菜", "西红柿", "番茄", "土豆", "马铃薯", "鸡", "鸭", "牛",
            "猪", "羊", "虾", "蟹", "贝", "鱿鱼", "三文鱼", "鲑鱼", "鳕鱼",
            "苹果", "香蕉", "橙", "橘", "柠檬", "葡萄", "草莓", "蓝莓", "芒果",
            "西瓜", "木瓜", "菠萝", "荔枝", "龙眼", "柿子", "梨", "桃", "杏",
            "食物", "食材", "配料", "调料", "酱", "醋", "油", "盐", "糖",
            "胡萝卜", "黄瓜", "冬瓜", "南瓜", "苦瓜", "丝瓜", "茄子", "辣椒",
            "花菜", "西兰花", "菠菜", "生菜", "芹菜", "韭菜", "蒜苗", "豆芽",
            "玉米", "红薯", "山药", "芋头", "莲藕", "竹笋", "香菇", "蘑菇",
            "木耳", "银耳", "海带", "紫菜", "豆腐", "豆皮", "腐竹", "豆干"
        )
        return foodKeywords.any { keyword.contains(it) || it.contains(keyword) }
    }
    
    /**
     * 将识别结果转换为FoodDetection格式
     */
    fun toFoodDetections(ingredients: List<Pair<String, Float>>): String {
        val jsonArray = JSONArray()
        ingredients.forEachIndexed { index, (name, confidence) ->
            val obj = JSONObject().apply {
                put("name", name)
                put("confidence", confidence)
                // 生成模拟位置（分散布局）
                put("x", 0.1f + (index % 3) * 0.3f)
                put("y", 0.2f + (index / 3) * 0.25f)
                put("width", 0.25f)
                put("height", 0.2f)
            }
            jsonArray.put(obj)
        }
        return jsonArray.toString()
    }
}
