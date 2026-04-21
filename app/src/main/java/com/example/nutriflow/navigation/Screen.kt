package com.example.nutriflow.navigation

/**
 * Navigation routes for NutriFlow app
 */
sealed class Screen(val route: String) {
    // Auth
    data object Login : Screen("login")

    // Main tabs
    data object Home : Screen("home")
    data object Recipes : Screen("recipes")
    data object Scan : Screen("scan")
    data object ShoppingList : Screen("shopping_list")
    data object Profile : Screen("profile")

    // Detail screens
    data object RecipeDetail : Screen("recipe_detail/{recipeId}") {
        fun createRoute(recipeId: String) = "recipe_detail/$recipeId"
    }
    data object Pantry : Screen("pantry")
    data object RecipeMatching : Screen("recipe_matching")
    data object DietaryPreferences : Screen("dietary_preferences")
    data object Achievements : Screen("achievements")
    data object NutritionReport : Screen("nutrition_report")
    data object ArCooking : Screen("ar_cooking/{recipeId}") {
        fun createRoute(recipeId: String) = "ar_cooking/$recipeId"
    }
    data object Notifications : Screen("notifications")
    data object CookingHistory : Screen("cooking_history")
    data object CreateRecipe : Screen("create_recipe")
    data object FamilyMembers : Screen("family_members")
}

/**
 * Bottom navigation items
 */
enum class BottomNavItem(
    val route: String,
    val label: String,
    val icon: String // Using Material Icon name as string
) {
    HOME("home", "首页", "home"),
    RECIPES("recipes", "食谱", "menu_book"),
    SCAN("scan", "扫描", "document_scanner"),
    SHOPPING("shopping_list", "清单", "checklist"),
    PROFILE("profile", "我的", "person")
}
