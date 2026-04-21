package com.example.nutriflow.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.nutriflow.ui.screens.*
import com.example.nutriflow.ui.viewmodel.AuthState
import com.example.nutriflow.ui.viewmodel.AuthViewModel
import com.example.nutriflow.ui.viewmodel.LoginState
import com.example.nutriflow.ui.viewmodel.PantryViewModel
import kotlinx.coroutines.launch

@Composable
fun NutriFlowNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel = viewModel()
) {
    val loginState by authViewModel.loginState.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val user = (authState as? AuthState.Authenticated)?.user

    // 创建一个共享的 PantryViewModel，以便在扫描页面添加的食材能在库存页面看到
    val pantryViewModel: PantryViewModel = viewModel()

    // 加载烹饪历史统计数据
    var inventoryCount by remember { mutableStateOf(0) }
    var monthlyRecipeCount by remember { mutableStateOf(0) }
    val repository = com.example.nutriflow.data.repository.BmobRepository()
    val scope = rememberCoroutineScope()

    LaunchedEffect(user) {
        user?.let {
            pantryViewModel.setUserId(it.objectId)

            // 加载统计数据
            scope.launch {
                // 获取库存数量
                repository.getFoodItems(it.objectId)
                    .onSuccess { items ->
                        inventoryCount = items.size
                    }

                // 获取本月的烹饪记录
                repository.getCookingHistory(it.objectId)
                    .onSuccess { history ->
                        val calendar = java.util.Calendar.getInstance()
                        val currentMonth = calendar.get(java.util.Calendar.MONTH)
                        val currentYear = calendar.get(java.util.Calendar.YEAR)

                        monthlyRecipeCount = history.count { record ->
                            val recordCalendar = java.util.Calendar.getInstance().apply {
                                time = record.cookedAt
                            }
                            recordCalendar.get(java.util.Calendar.MONTH) == currentMonth &&
                            recordCalendar.get(java.util.Calendar.YEAR) == currentYear
                        }
                    }
            }
        }
    }
    
    // 当用户登录状态变化时同步用户ID给 pantryViewModel
    LaunchedEffect(user) {
        user?.let {
            pantryViewModel.setUserId(it.objectId)
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
        enterTransition = {
            fadeIn(animationSpec = tween(300))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(300))
        }
    ) {
        // Auth
        composable(Screen.Login.route) {
            LaunchedEffect(loginState) {
                if (loginState is LoginState.Success) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                    authViewModel.resetLoginState()
                }
            }

            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onLogin = { username, password ->
                    authViewModel.login(username, password)
                },
                onRegister = { username, password, confirmPassword ->
                    authViewModel.register(username, password, confirmPassword)
                },
                isLoading = loginState is LoginState.Loading,
                errorMessage = (loginState as? LoginState.Error)?.message,
                onClearError = { authViewModel.resetLoginState() }
            )
        }

        // Main tabs
        composable(Screen.Home.route) {
            ChefDashboardScreen(
                authViewModel = authViewModel,
                pantryViewModel = pantryViewModel,
                onNavigateToPantry = { navController.navigate(Screen.Pantry.route) },
                onNavigateToScan = { navController.navigate(Screen.Scan.route) },
                onNavigateToRecipeMatching = { navController.navigate(Screen.RecipeMatching.route) },
                onNavigateToRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                onNavigateToNotifications = { navController.navigate(Screen.Notifications.route) }
            )
        }

        composable(Screen.Recipes.route) {
            RecipeCollectionScreen(
                onNavigateToRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                onNavigateToCreateRecipe = {
                    navController.navigate(Screen.CreateRecipe.route)
                }
            )
        }

        composable(Screen.Scan.route) {
            AiVisionScannerScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPantry = { navController.navigate(Screen.Pantry.route) },
                onNavigateToRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                pantryViewModel = pantryViewModel // 传入共享的 ViewModel
            )
        }

        composable(Screen.ShoppingList.route) {
            ShoppingListScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                user = user,
                onUpdateProfile = { nickname, avatarPath ->
                    authViewModel.updateProfile(nickname, avatarPath)
                },
                onNavigateToPreferences = { navController.navigate(Screen.DietaryPreferences.route) },
                onNavigateToAchievements = { navController.navigate(Screen.Achievements.route) },
                onNavigateToNutritionReport = { navController.navigate(Screen.NutritionReport.route) },
                onNavigateToCookingHistory = { navController.navigate(Screen.CookingHistory.route) },
                onNavigateToFamilyMembers = { navController.navigate(Screen.FamilyMembers.route) },
                onNavigateToNotifications = { navController.navigate(Screen.Notifications.route) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                inventoryCount = inventoryCount,
                monthlyRecipeCount = monthlyRecipeCount
            )
        }

        // Detail screens
        composable(Screen.Pantry.route) {
            SmartPantryScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToScan = { navController.navigate(Screen.Scan.route) },
                onNavigateToRecipeMatching = { navController.navigate(Screen.RecipeMatching.route) },
                onNavigateToShoppingList = { navController.navigate(Screen.ShoppingList.route) },
                viewModel = pantryViewModel // 传入共享的 ViewModel
            )
        }

        composable(Screen.RecipeMatching.route) {
            RecipeMatchingScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                pantryViewModel = pantryViewModel
            )
        }

        composable(
            route = Screen.RecipeDetail.route,
            arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString("recipeId") ?: ""
            RecipeDetailScreen(
                recipeId = recipeId,
                onNavigateBack = { navController.popBackStack() },
                onStartArCooking = {
                    navController.navigate(Screen.ArCooking.createRoute(recipeId))
                }
            )
        }

        composable(Screen.DietaryPreferences.route) {
            DietaryPreferencesScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Achievements.route) {
            AchievementsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.NutritionReport.route) {
            NutritionReportScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Notifications.route) {
            NotificationScreen(
                onNavigateBack = { navController.popBackStack() },
                onNotificationClick = { notification ->
                    // Handle notification click - navigate to related content
                }
            )
        }

        composable(
            route = Screen.ArCooking.route,
            arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString("recipeId") ?: ""
            ArCookingScreen(
                recipeId = recipeId,
                userId = user?.objectId ?: "",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.CookingHistory.route) {
            CookingHistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                }
            )
        }

        composable(Screen.CreateRecipe.route) {
            CreateRecipeScreen(
                userId = user?.objectId ?: "",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.FamilyMembers.route) {
            FamilyMembersScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
