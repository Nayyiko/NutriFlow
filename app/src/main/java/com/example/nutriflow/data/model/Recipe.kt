package com.example.nutriflow.data.model

import java.util.Date

/**
 * 食谱数据模型 - 对应Bmob Recipe表
 */
data class Recipe(
    val objectId: String = "",
    val name: String = "",
    val imageUrl: String = "",
    val description: String = "",
    val cookingTime: Int = 0, // 分钟
    val calories: Int = 0,
    val difficulty: Difficulty = Difficulty.EASY,
    val ingredients: List<RecipeIngredient> = emptyList(),
    val steps: List<CookingStep> = emptyList(),
    val tags: List<String> = emptyList(),
    val isZeroWaste: Boolean = false, // 零浪费标签
    val matchPercentage: Int = 0, // 库存匹配度
    val isFavorite: Boolean = false, // 是否已收藏
    val cuisineType: String = "", // 菜系类型：川菜、粤菜、西式等
    val mealType: String = "", // 用餐场景：早餐、午餐、晚餐、加餐
    val cookingMethod: String = "", // 烹饪方式：快手菜、煲汤、凉拌等
    val createdAt: Date = Date()
)

data class RecipeIngredient(
    val name: String = "",
    val quantity: String = "",
    val unit: String = "",
    val isInStock: Boolean = false, // 是否已有库存
    val icon: String = ""
)

data class CookingStep(
    val stepNumber: Int = 0,
    val description: String = "",
    val imageUrl: String = "",
    val duration: Int = 0 // 秒
)

enum class Difficulty(val displayName: String) {
    EASY("简单"),
    MEDIUM("中等"),
    HARD("困难")
}
