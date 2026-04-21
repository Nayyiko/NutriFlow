package com.example.nutriflow.data.repository

import android.util.Log
import com.example.nutriflow.data.model.*
import com.example.nutriflow.network.*
import com.google.gson.Gson
import kotlinx.coroutines.suspendCancellableCoroutine
import cn.bmob.v3.BmobQuery
import cn.bmob.v3.BmobUser
import cn.bmob.v3.exception.BmobException
import cn.bmob.v3.listener.FindListener
import cn.bmob.v3.listener.SaveListener
import cn.bmob.v3.listener.UpdateListener
import cn.bmob.v3.listener.LogInListener
import cn.bmob.v3.datatype.BmobDate
import cn.bmob.v3.datatype.BmobFile
import cn.bmob.v3.listener.UploadFileListener
import kotlin.coroutines.resume
import java.io.File
import java.util.*

/**
 * Bmob数据仓储 - 使用官方SDK
 */
class BmobRepository {

    private val gson = Gson()

    // ==================== 用户认证与资料 ====================

    suspend fun register(
        username: String,
        password: String,
        email: String? = null,
        nickname: String? = null
    ): Result<User> = suspendCancellableCoroutine { continuation ->
        val user = AppUser()
        user.username = username
        user.setPassword(password)
        if (email != null) user.email = email
        if (nickname != null) user.nickname = nickname

        user.signUp(object : SaveListener<AppUser>() {
            override fun done(u: AppUser?, e: BmobException?) {
                if (e == null && u != null) {
                    continuation.resume(Result.success(u.toUser()))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("注册失败")))
                }
            }
        })
    }

    suspend fun login(username: String, password: String): Result<User> = suspendCancellableCoroutine { continuation ->
        BmobUser.loginByAccount(username, password, object : LogInListener<AppUser>() {
            override fun done(user: AppUser?, e: BmobException?) {
                if (e == null && user != null) {
                    continuation.resume(Result.success(user.toUser()))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("登录失败: ${e?.message}")))
                }
            }
        })
    }

    /**
     * 更新用户信息
     */
    suspend fun updateUser(userId: String, nickname: String?, avatarUrl: String?): Result<User> = suspendCancellableCoroutine { continuation ->
        val newUser = AppUser()
        if (nickname != null) newUser.nickname = nickname
        if (avatarUrl != null) newUser.avatarUrl = avatarUrl
        
        newUser.update(userId, object : UpdateListener() {
            override fun done(e: BmobException?) {
                if (e == null) {
                    // 更新成功后，手动更新本地缓存的用户信息
                    val currentBmobUser = BmobUser.getCurrentUser(AppUser::class.java)
                    if (currentBmobUser != null) {
                        // 更新本地缓存的值
                        if (nickname != null) currentBmobUser.nickname = nickname
                        if (avatarUrl != null) currentBmobUser.avatarUrl = avatarUrl
                        continuation.resume(Result.success(currentBmobUser.toUser()))
                    } else {
                        // 构造一个包含更新后数据的User对象
                        val updatedUser = User(
                            objectId = userId,
                            username = "",
                            nickname = nickname ?: "",
                            avatarUrl = avatarUrl ?: "",
                            email = "",
                            createdAt = "",
                            sessionToken = ""
                        )
                        continuation.resume(Result.success(updatedUser))
                    }
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    /**
     * 上传头像文件
     */
    suspend fun uploadAvatar(filePath: String): Result<String> = suspendCancellableCoroutine { continuation ->
        val file = File(filePath)
        if (!file.exists()) {
            Log.e("BmobRepository", "上传失败：文件不存在 -> $filePath")
            continuation.resume(Result.failure(Exception("文件不存在: $filePath")))
            return@suspendCancellableCoroutine
        }

        val bmobFile = BmobFile(file)
        bmobFile.uploadblock(object : UploadFileListener() {
            override fun done(e: BmobException?) {
                if (e == null) {
                    Log.d("BmobRepository", "文件上传成功: ${bmobFile.url}")
                    continuation.resume(Result.success(bmobFile.url))
                } else {
                    Log.e("BmobRepository", "Bmob文件上传失败: ${e.errorCode} - ${e.message}")
                    continuation.resume(Result.failure(e))
                }
            }

            override fun onProgress(value: Int?) {
                Log.d("BmobRepository", "上传进度: $value%")
            }
        })
    }

    // ==================== 食材管理 ====================

    suspend fun getFoodItems(userId: String): Result<List<FoodItem>> = suspendCancellableCoroutine { continuation ->
        val query = BmobQuery<BmobFoodItem>()
        query.addWhereEqualTo("userId", userId)
        query.order("expiryDate")
        query.findObjects(object : FindListener<BmobFoodItem>() {
            override fun done(list: MutableList<BmobFoodItem>?, e: BmobException?) {
                if (e == null) {
                    val items = list?.map { it.toFoodItem() } ?: emptyList()
                    continuation.resume(Result.success(items))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    suspend fun addFoodItem(item: FoodItem, userId: String): Result<String> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobFoodItem().apply {
            name = item.name
            quantity = item.quantity
            unit = item.unit
            category = item.category.name.lowercase()
            expiryDate = item.expiryDate?.let { BmobDate(it) }
            imageUrl = item.imageUrl
            location = item.location
            this.userId = userId
        }

        bmobItem.save(object : SaveListener<String>() {
            override fun done(objectId: String?, e: BmobException?) {
                if (e == null && objectId != null) {
                    continuation.resume(Result.success(objectId))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("添加食材失败")))
                }
            }
        })
    }

    suspend fun updateFoodItem(item: FoodItem): Result<Unit> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobFoodItem().apply {
            objectId = item.objectId
            name = item.name
            quantity = item.quantity
            unit = item.unit
            category = item.category.name.lowercase()
            expiryDate = item.expiryDate?.let { BmobDate(it) }
            imageUrl = item.imageUrl
            location = item.location
        }

        bmobItem.update(item.objectId, object : UpdateListener() {
            override fun done(e: BmobException?) {
                if (e == null) {
                    continuation.resume(Result.success(Unit))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    suspend fun updateFoodItem(objectId: String, updates: Map<String, Any>): Result<Unit> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobFoodItem()
        bmobItem.objectId = objectId
        updates.forEach { (k, v) -> bmobItem.setValue(k, v) }
        
        bmobItem.update(objectId, object : UpdateListener() {
            override fun done(e: BmobException?) {
                if (e == null) {
                    continuation.resume(Result.success(Unit))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    suspend fun deleteFoodItem(objectId: String): Result<Unit> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobFoodItem()
        bmobItem.objectId = objectId
        bmobItem.delete(object : UpdateListener() {
            override fun done(e: BmobException?) {
                if (e == null) {
                    continuation.resume(Result.success(Unit))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    // ==================== 食谱管理 (合并到 BmobFavoriteRecipe) ====================

    suspend fun getRecipes(): Result<List<Recipe>> = suspendCancellableCoroutine { continuation ->
        val query = BmobQuery<BmobFavoriteRecipe>()
        // 这里默认获取所有的公共食谱 or 用户收藏的食谱
        query.findObjects(object : FindListener<BmobFavoriteRecipe>() {
            override fun done(list: MutableList<BmobFavoriteRecipe>?, e: BmobException?) {
                if (e == null) {
                    val recipes = list?.map { it.toRecipe(gson) } ?: emptyList()
                    continuation.resume(Result.success(recipes))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    suspend fun getRecipe(objectId: String): Result<Recipe> = suspendCancellableCoroutine { continuation ->
        val query = BmobQuery<BmobFavoriteRecipe>()
        query.getObject(objectId, object : cn.bmob.v3.listener.QueryListener<BmobFavoriteRecipe>() {
            override fun done(obj: BmobFavoriteRecipe?, e: BmobException?) {
                if (e == null && obj != null) {
                    continuation.resume(Result.success(obj.toRecipe(gson)))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("获取食谱失败")))
                }
            }
        })
    }

    /**
     * 用户添加自定义食谱，直接存入 BmobFavoriteRecipe 并标记为 isOwnRecipe
     */
    suspend fun addRecipe(recipe: Recipe, userId: String): Result<String> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobFavoriteRecipe().apply {
            recipeName = recipe.name
            recipeDescription = recipe.description
            recipeImageUrl = recipe.imageUrl
            cookingTime = recipe.cookingTime
            calories = recipe.calories
            difficulty = recipe.difficulty.name
            ingredients = gson.toJson(recipe.ingredients)
            steps = gson.toJson(recipe.steps)
            tags = gson.toJson(recipe.tags)
            isZeroWaste = recipe.isZeroWaste
            cuisineType = recipe.cuisineType
            mealType = recipe.mealType
            cookingMethod = recipe.cookingMethod
            this.userId = userId
            this.isOwnRecipe = true
            this.favoritedAt = BmobDate(Date())
            this.recipeId = "" // 自建食谱没有外部 ID
        }

        bmobItem.save(object : SaveListener<String>() {
            override fun done(objectId: String?, e: BmobException?) {
                if (e == null && objectId != null) {
                    continuation.resume(Result.success(objectId))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("保存食谱失败")))
                }
            }
        })
    }

    // ==================== 购物清单管理 ====================

    suspend fun getShoppingItems(userId: String): Result<List<ShoppingItem>> = suspendCancellableCoroutine { continuation ->
        val query = BmobQuery<BmobShoppingItem>()
        query.addWhereEqualTo("userId", userId)
        query.order("-createdAt")
        query.findObjects(object : FindListener<BmobShoppingItem>() {
            override fun done(list: MutableList<BmobShoppingItem>?, e: BmobException?) {
                if (e == null) {
                    val items = list?.map { it.toShoppingItem() } ?: emptyList()
                    continuation.resume(Result.success(items))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    suspend fun addShoppingItem(item: ShoppingItem, userId: String): Result<String> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobShoppingItem().apply {
            name = item.name
            quantity = item.quantity
            category = item.category
            location = item.location
            isChecked = item.isChecked
            isAiSuggestion = item.isAiSuggestion
            suggestionReason = item.suggestionReason
            this.userId = userId
        }

        bmobItem.save(object : SaveListener<String>() {
            override fun done(objectId: String?, e: BmobException?) {
                if (e == null && objectId != null) {
                    continuation.resume(Result.success(objectId))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("添加购物清单失败")))
                }
            }
        })
    }

    suspend fun updateShoppingItem(objectId: String, updates: Map<String, Any>): Result<Unit> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobShoppingItem()
        bmobItem.objectId = objectId
        updates.forEach { (k, v) -> bmobItem.setValue(k, v) }
        bmobItem.update(objectId, object : UpdateListener() {
            override fun done(e: BmobException?) {
                if (e == null) {
                    continuation.resume(Result.success(Unit))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    suspend fun deleteShoppingItem(objectId: String): Result<Unit> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobShoppingItem()
        bmobItem.objectId = objectId
        bmobItem.delete(object : UpdateListener() {
            override fun done(e: BmobException?) {
                if (e == null) {
                    continuation.resume(Result.success(Unit))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    // ==================== 收藏食谱管理 ====================

    /**
     * 添加收藏食谱
     */
    suspend fun addFavoriteRecipe(favoriteRecipe: FavoriteRecipe, userId: String): Result<String> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobFavoriteRecipe().apply {
            recipeId = favoriteRecipe.recipeId
            recipeName = favoriteRecipe.recipeName
            recipeImageUrl = favoriteRecipe.recipeImageUrl
            recipeDescription = favoriteRecipe.recipeDescription
            cookingTime = favoriteRecipe.cookingTime
            calories = favoriteRecipe.calories
            ingredients = gson.toJson(favoriteRecipe.ingredients)
            steps = gson.toJson(favoriteRecipe.steps)
            this.userId = userId
            this.isOwnRecipe = false
            this.favoritedAt = BmobDate(Date())
        }

        bmobItem.save(object : SaveListener<String>() {
            override fun done(objectId: String?, e: BmobException?) {
                if (e == null && objectId != null) {
                    continuation.resume(Result.success(objectId))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("收藏食谱失败")))
                }
            }
        })
    }

    /**
     * 获取用户收藏的食谱列表
     */
    suspend fun getFavoriteRecipes(userId: String): Result<List<FavoriteRecipe>> = suspendCancellableCoroutine { continuation ->
        val query = BmobQuery<BmobFavoriteRecipe>()
        query.addWhereEqualTo("userId", userId)
        query.order("-favoritedAt")
        query.findObjects(object : FindListener<BmobFavoriteRecipe>() {
            override fun done(list: MutableList<BmobFavoriteRecipe>?, e: BmobException?) {
                if (e == null) {
                    val favorites = list?.map { it.toFavoriteRecipe(gson) } ?: emptyList()
                    continuation.resume(Result.success(favorites))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    /**
     * 检查食谱是否已被用户收藏
     */
    suspend fun isRecipeFavorited(recipeId: String, userId: String): Result<Boolean> = suspendCancellableCoroutine { continuation ->
        val query = BmobQuery<BmobFavoriteRecipe>()
        query.addWhereEqualTo("recipeId", recipeId)
        query.addWhereEqualTo("userId", userId)
        query.findObjects(object : FindListener<BmobFavoriteRecipe>() {
            override fun done(list: MutableList<BmobFavoriteRecipe>?, e: BmobException?) {
                if (e == null) {
                    continuation.resume(Result.success(!list.isNullOrEmpty()))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    /**
     * 移除收藏食谱
     * @param identifier 可能是外部食谱 ID (recipeId)，也可能是自建食谱的 objectId
     */
    suspend fun removeFavoriteRecipe(identifier: String, userId: String): Result<Unit> = suspendCancellableCoroutine { continuation ->
        val queryRecipeId = BmobQuery<BmobFavoriteRecipe>()
        queryRecipeId.addWhereEqualTo("recipeId", identifier)
        queryRecipeId.addWhereEqualTo("userId", userId)

        val queryObjectId = BmobQuery<BmobFavoriteRecipe>()
        queryObjectId.addWhereEqualTo("objectId", identifier)
        queryObjectId.addWhereEqualTo("userId", userId)

        val queries = mutableListOf(queryRecipeId, queryObjectId)
        val mainQuery = BmobQuery<BmobFavoriteRecipe>()
        mainQuery.or(queries)

        mainQuery.findObjects(object : FindListener<BmobFavoriteRecipe>() {
            override fun done(list: MutableList<BmobFavoriteRecipe>?, e: BmobException?) {
                if (e == null && !list.isNullOrEmpty()) {
                    val item = list.first()
                    item.delete(object : UpdateListener() {
                        override fun done(e: BmobException?) {
                            if (e == null) {
                                continuation.resume(Result.success(Unit))
                            } else {
                                continuation.resume(Result.failure(e))
                            }
                        }
                    })
                } else if (e != null) {
                    continuation.resume(Result.failure(e))
                } else {
                    continuation.resume(Result.success(Unit))
                }
            }
        })
    }

    // ==================== 烹饪历史 ====================

    /**
     * 获取烹饪历史记录
     */
    suspend fun getCookingHistory(userId: String): Result<List<CookingHistory>> = suspendCancellableCoroutine { continuation ->
        val query = BmobQuery<BmobCookingHistory>()
        query.addWhereEqualTo("userId", userId)
        query.order("-cookedAt")
        query.findObjects(object : FindListener<BmobCookingHistory>() {
            override fun done(list: MutableList<BmobCookingHistory>?, e: BmobException?) {
                if (e == null) {
                    val history = list?.map { it.toCookingHistory() } ?: emptyList()
                    continuation.resume(Result.success(history))
                } else {
                    continuation.resume(Result.failure(e))
                }
            }
        })
    }

    /**
     * 添加烹饪历史记录
     */
    suspend fun addCookingHistory(history: CookingHistory, userId: String): Result<String> = suspendCancellableCoroutine { continuation ->
        val bmobItem = BmobCookingHistory().apply {
            recipeId = history.recipeId
            recipeName = history.recipeName
            recipeImageUrl = history.recipeImageUrl
            cookingTime = history.cookingTime
            cookedAt = BmobDate(history.cookedAt)
            this.userId = userId
        }

        bmobItem.save(object : SaveListener<String>() {
            override fun done(objectId: String?, e: BmobException?) {
                if (e == null && objectId != null) {
                    continuation.resume(Result.success(objectId))
                } else {
                    continuation.resume(Result.failure(e ?: Exception("添加烹饪历史失败")))
                }
            }
        })
    }
}
