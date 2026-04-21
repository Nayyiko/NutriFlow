package com.example.nutriflow.data.model

/**
 * 购物清单项数据模型
 */
data class ShoppingItem(
    val objectId: String = "",
    val name: String = "",
    val quantity: String = "",
    val category: String = "",
    val location: String = "", // 超市区域位置
    val isChecked: Boolean = false,
    val isAiSuggestion: Boolean = false, // AI智能推荐
    val suggestionReason: String = "", // 推荐原因
    val userId: String = ""
)

/**
 * 用户偏好数据模型
 */
data class UserPreferences(
    val objectId: String = "",
    val userId: String = "",
    // 口味偏好 (0-100)
    val sourPreference: Int = 50,
    val sweetPreference: Int = 50,
    val bitterPreference: Int = 50,
    val spicyPreference: Int = 50,
    val saltyPreference: Int = 50,
    val umamiPreference: Int = 50,
    // 健康模式
    val isHighProtein: Boolean = false,
    val isLowSalt: Boolean = false,
    val isKeto: Boolean = false,
    val isVegetarian: Boolean = false,
    // 忌口列表
    val blacklistedIngredients: List<String> = emptyList()
)

/**
 * 成就数据模型
 */
data class Achievement(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val icon: String = "",
    val progress: Int = 0,
    val maxProgress: Int = 100,
    val isUnlocked: Boolean = false,
    val unlockedDate: String = ""
)

/**
 * 用户数据模型
 */
data class User(
    val objectId: String = "",
    val username: String = "",
    val nickname: String = "",
    val avatarUrl: String = "",
    val email: String = "",
    val createdAt: String = "",
    val sessionToken: String = ""
)

/**
 * 烹饪历史数据模型
 */
data class CookingHistory(
    val objectId: String = "",
    val recipeId: String = "",
    val recipeName: String = "",
    val recipeImageUrl: String = "",
    val cookingTime: Int = 0,
    val cookedAt: java.util.Date = java.util.Date(),
    val userId: String = "",
    val consumedIngredients: String = "" // 已消耗的食材
)

/**
 * 收藏食谱数据模型
 */
data class FavoriteRecipe(
    val objectId: String = "",
    val recipeId: String = "",
    val recipeName: String = "",
    val recipeImageUrl: String = "",
    val recipeDescription: String = "",
    val cookingTime: Int = 0,
    val calories: Int = 0,
    val ingredients: List<RecipeIngredient> = emptyList(), // Added to fix missing details
    val steps: List<CookingStep> = emptyList(), // Added to fix missing details
    val favoritedAt: java.util.Date = java.util.Date(),
    val userId: String = ""
)
