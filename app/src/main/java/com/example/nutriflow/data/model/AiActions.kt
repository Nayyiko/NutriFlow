package com.example.nutriflow.data.model

import com.google.gson.annotations.SerializedName

/**
 * AI生成的临时食谱结构用于从Coze Bot的JSON中解析数据
 * 与APP原有的 [Recipe] 模型兼容，但专门适配 AI 输出格式
 */
data class AiRecipe(
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String,
    @SerializedName("calories") val calories: Int,
    @SerializedName("time_minutes") val cookingTime: Int,
    @SerializedName("ingredients") val ingredients: List<AiIngredient>,
    @SerializedName("steps") val steps: List<String>,
    @SerializedName("difficulty") val difficulty: String = "Medium",
    // 用于 AR 烹饪或其他 UI 展示的简单标签
    @SerializedName("tags") val tags: List<String> = emptyList()
) {
    fun toRecipe(): Recipe {
        return Recipe(
            objectId = "ai_gen_${System.currentTimeMillis()}", // 临时 ID
            name = name,
            imageUrl = "", // AI暂不生成图片，使用默认
            description = description,
            cookingTime = cookingTime,
            calories = calories,
            difficulty = try {
                Difficulty.valueOf(difficulty.uppercase())
            } catch (e: Exception) {
                Difficulty.MEDIUM
            },
            ingredients = ingredients.map { it.toRecipeIngredient() },
            steps = steps.mapIndexed { index, desc -> CookingStep(index + 1, desc, "") },
            tags = tags,
            isZeroWaste = true
        )
    }
}

data class AiIngredient(
    @SerializedName("name") val name: String,
    @SerializedName("amount") val amount: String
) {
    fun toRecipeIngredient(): RecipeIngredient {
        // 尝试从 "200g" 拆分出数量和单位，简化处理
        // RecipeIngredient takes string quantity
        val quantityStr = amount.filter { it.isDigit() || it == '.' }
        val unitStr = amount.filter { !it.isDigit() && it != '.' }.trim().ifEmpty { "个" }
        return RecipeIngredient(name, quantityStr, unitStr)
    }
}
