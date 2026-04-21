package com.example.nutriflow.data.repository

import com.example.nutriflow.data.model.Recipe
import com.example.nutriflow.data.model.Difficulty
import com.example.nutriflow.data.model.RecipeIngredient
import com.example.nutriflow.data.model.CookingStep

/**
 * 全局食谱仓储，管理 Bmob 远程数据和 AI 生成的临时数据
 */
object RecipeRepository {
    private val bmobRepository = BmobRepository()
    
    // 内存缓存，用于存储 AI 生成的食谱或示例数据
    private val transientRecipes = mutableMapOf<String, Recipe>()

    init {
        // 注册示例数据（对应 ChefDashboardScreen 中的 dailyRecipe）
        registerSampleRecipes()
    }

    /**
     * 注册/缓存一个临时食谱
     */
    fun registerRecipe(recipe: Recipe) {
        transientRecipes[recipe.objectId] = recipe
    }

    /**
     * 获取食谱详情
     */
    suspend fun getRecipe(recipeId: String): Result<Recipe> {
        // 1. 先从内存缓存查找（AI 食谱或示例数据）
        transientRecipes[recipeId]?.let {
            return Result.success(it)
        }

        // 2. 如果缓存没有，且不是 AI ID，则从 Bmob 获取
        if (!recipeId.startsWith("ai_")) {
            return bmobRepository.getRecipe(recipeId)
        }

        return Result.failure(Exception("未找到该食谱详情"))
    }

    private fun registerSampleRecipes() {
        val dailyRecipe = Recipe(
            objectId = "1",
            name = "奶油菠菜意面",
            description = "完美消耗即将过期的菠菜和鲜牛奶。只需15分钟，美味即可上桌。",
            imageUrl = "https://images.unsplash.com/photo-1621996346565-e3dbc646d9a9?w=800",
            cookingTime = 15,
            calories = 450,
            difficulty = Difficulty.EASY,
            isZeroWaste = true,
            matchPercentage = 100,
            ingredients = listOf(
                RecipeIngredient("意大利面", "200", "g", true),
                RecipeIngredient("新鲜菠菜", "100", "g", true),
                RecipeIngredient("鲜牛奶", "150", "ml", true),
                RecipeIngredient("淡奶油", "50", "ml", false),
                RecipeIngredient("大蒜", "2", "瓣", true),
                RecipeIngredient("帕玛森芝士碎", "20", "g", false)
            ),
            steps = listOf(
                CookingStep(1, "烧一锅水，加入少许盐，水开后放入意面，煮约8-10分钟至熟。", "", 600),
                CookingStep(2, "菠菜洗净焯水，挤干水分后切碎。大蒜切末。", "", 120),
                CookingStep(3, "锅中放入少许橄榄油，炒香蒜末。", "", 30),
                CookingStep(4, "倒入牛奶和淡奶油，小火煮至微沸。", "", 180),
                CookingStep(5, "加入菠菜碎，搅拌均匀，加入盐和黑胡椒调味。", "", 60),
                CookingStep(6, "放入煮好的意面，让面条均匀裹上奶油酱汁即可。", "", 90)
            )
        )
        registerRecipe(dailyRecipe)
    }
}
