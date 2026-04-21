package com.example.nutriflow.network

import cn.bmob.v3.BmobObject
import cn.bmob.v3.BmobUser
import cn.bmob.v3.datatype.BmobDate
import com.example.nutriflow.data.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

/**
 * Bmob用户模型
 */
class AppUser : BmobUser() {
    var nickname: String? = null
    var avatarUrl: String? = null

    fun toUser(): User {
        return User(
            objectId = objectId ?: "",
            username = username ?: "",
            nickname = nickname ?: "",
            avatarUrl = avatarUrl ?: "",
            email = email ?: "",
            createdAt = createdAt ?: "",
            sessionToken = sessionToken ?: ""
        )
    }
}

/**
 * 食材模型
 */
class BmobFoodItem : BmobObject() {
    var name: String? = null
    var quantity: String? = null
    var unit: String? = null
    var category: String? = null
    var expiryDate: BmobDate? = null
    var imageUrl: String? = null
    var location: String? = null
    var userId: String? = null

    fun toFoodItem(): FoodItem {
        val expiry = expiryDate?.let { 
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
                sdf.parse(it.date)
            } catch (e: Exception) {
                null
            }
        }
        
        val days = expiry?.let {
            val diff = it.time - System.currentTimeMillis()
            (diff / (1000 * 60 * 60 * 24)).toInt()
        } ?: 0

        return FoodItem(
            objectId = objectId ?: "",
            name = name ?: "",
            quantity = quantity ?: "",
            unit = unit ?: "",
            category = try { FoodCategory.valueOf(category?.uppercase() ?: "OTHER") } catch(e: Exception) { FoodCategory.OTHER },
            expiryDate = expiry,
            daysUntilExpiry = days,
            imageUrl = imageUrl ?: "",
            userId = userId ?: "",
            location = location ?: ""
        )
    }
}

/**
 * 购物清单项模型
 */
class BmobShoppingItem : BmobObject() {
    var name: String? = null
    var quantity: String? = null
    var category: String? = null
    var location: String? = null
    var isChecked: Boolean? = null
    var isAiSuggestion: Boolean? = null
    var suggestionReason: String? = null
    var userId: String? = null

    fun toShoppingItem(): ShoppingItem {
        return ShoppingItem(
            objectId = objectId ?: "",
            name = name ?: "",
            quantity = quantity ?: "",
            category = category ?: "",
            location = location ?: "",
            isChecked = isChecked ?: false,
            isAiSuggestion = isAiSuggestion ?: false,
            suggestionReason = suggestionReason ?: "",
            userId = userId ?: ""
        )
    }
}

/**
 * 用户偏好模型
 */
class BmobUserPreferences : BmobObject() {
    var userId: String? = null
    var sourPreference: Int? = null
    var sweetPreference: Int? = null
    var bitterPreference: Int? = null
    var spicyPreference: Int? = null
    var saltyPreference: Int? = null
    var umamiPreference: Int? = null
    var isHighProtein: Boolean? = null
    var isLowSalt: Boolean? = null
    var isKeto: Boolean? = null
    var isVegetarian: Boolean? = null
    var blacklistedIngredients: String? = null // JSON String

    fun toUserPreferences(gson: Gson): UserPreferences {
        val blacklistType = object : TypeToken<List<String>>() {}.type
        val blacklist: List<String> = try {
            gson.fromJson(blacklistedIngredients, blacklistType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        return UserPreferences(
            objectId = objectId ?: "",
            userId = userId ?: "",
            sourPreference = sourPreference ?: 50,
            sweetPreference = sweetPreference ?: 50,
            bitterPreference = bitterPreference ?: 50,
            spicyPreference = spicyPreference ?: 50,
            saltyPreference = saltyPreference ?: 50,
            umamiPreference = umamiPreference ?: 50,
            isHighProtein = isHighProtein ?: false,
            isLowSalt = isLowSalt ?: false,
            isKeto = isKeto ?: false,
            isVegetarian = isVegetarian ?: false,
            blacklistedIngredients = blacklist
        )
    }
}

/**
 * 烹饪历史模型
 */
class BmobCookingHistory : BmobObject() {
    var recipeId: String? = null
    var recipeName: String? = null
    var recipeImageUrl: String? = null
    var cookingTime: Int? = null
    var cookedAt: BmobDate? = null
    var userId: String? = null

    fun toCookingHistory(): CookingHistory {
        val date = cookedAt?.let {
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
                sdf.parse(it.date)
            } catch (e: Exception) {
                Date()
            }
        } ?: Date()

        return CookingHistory(
            objectId = objectId ?: "",
            recipeId = recipeId ?: "",
            recipeName = recipeName ?: "",
            recipeImageUrl = recipeImageUrl ?: "",
            cookingTime = cookingTime ?: 0,
            cookedAt = date,
            userId = userId ?: ""
        )
    }
}

/**
 * 统一食谱模型 (合并了之前的 BmobRecipe 和 BmobFavoriteRecipe)
 * 现在这个表既存储系统/他人发布的食谱，也存储用户的收藏和自建食谱
 */
class BmobFavoriteRecipe : BmobObject() {
    var recipeId: String? = null // 如果是收藏他人的，记录原 ID；如果是自建，则同 objectId
    var recipeName: String? = null
    var recipeImageUrl: String? = null
    var recipeDescription: String? = null
    var cookingTime: Int? = null
    var calories: Int? = null
    var difficulty: String? = null 
    var ingredients: String? = null // JSON String
    var steps: String? = null // JSON String
    var tags: String? = null // JSON String
    var isZeroWaste: Boolean? = null
    
    var userId: String? = null // 归属用户 ID
    var favoritedAt: BmobDate? = null
    var isOwnRecipe: Boolean? = false // 标识是否为用户自己创建的
    var cuisineType: String? = null // 菜系类型
    var mealType: String? = null // 用餐场景
    var cookingMethod: String? = null // 烹饪方式

    fun toRecipe(gson: Gson): Recipe {
        val ingredientsType = object : TypeToken<List<RecipeIngredient>>() {}.type
        val stepsType = object : TypeToken<List<CookingStep>>() {}.type
        val tagsType = object : TypeToken<List<String>>() {}.type

        return Recipe(
            objectId = objectId ?: "",
            name = recipeName ?: "",
            imageUrl = recipeImageUrl ?: "",
            description = recipeDescription ?: "",
            cookingTime = cookingTime ?: 0,
            calories = calories ?: 0,
            difficulty = try { Difficulty.valueOf(difficulty?.uppercase() ?: "MEDIUM") } catch(e: Exception) { Difficulty.MEDIUM },
            ingredients = try { gson.fromJson(ingredients, ingredientsType) ?: emptyList() } catch(e: Exception) { emptyList() },
            steps = try { gson.fromJson(steps, stepsType) ?: emptyList() } catch(e: Exception) { emptyList() },
            tags = try { gson.fromJson(tags, tagsType) ?: emptyList() } catch(e: Exception) { emptyList() },
            isZeroWaste = isZeroWaste ?: false
        )
    }

    fun toFavoriteRecipe(gson: Gson): FavoriteRecipe {
        val ingredientsType = object : TypeToken<List<RecipeIngredient>>() {}.type
        val stepsType = object : TypeToken<List<CookingStep>>() {}.type

        val date = favoritedAt?.let {
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
                sdf.parse(it.date)
            } catch (e: Exception) {
                Date()
            }
        } ?: Date()

        return FavoriteRecipe(
            objectId = objectId ?: "",
            recipeId = recipeId ?: objectId ?: "",
            recipeName = recipeName ?: "",
            recipeImageUrl = recipeImageUrl ?: "",
            recipeDescription = recipeDescription ?: "",
            cookingTime = cookingTime ?: 0,
            calories = calories ?: 0,
            ingredients = try { gson.fromJson(ingredients, ingredientsType) ?: emptyList() } catch(e: Exception) { emptyList() },
            steps = try { gson.fromJson(steps, stepsType) ?: emptyList() } catch(e: Exception) { emptyList() },
            favoritedAt = date,
            userId = userId ?: ""
        )
    }
}
