@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.nutriflow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.nutriflow.data.model.*
import com.example.nutriflow.ui.components.*
import com.example.nutriflow.ui.theme.*
import com.example.nutriflow.ui.viewmodel.AuthState
import com.example.nutriflow.ui.viewmodel.AuthViewModel
import com.example.nutriflow.ui.viewmodel.PantryViewModel
import com.example.nutriflow.ui.viewmodel.PantryUiState
import java.util.Date

@Composable
fun ChefDashboardScreen(
    onNavigateToPantry: () -> Unit,
    onNavigateToScan: () -> Unit,
    onNavigateToRecipeMatching: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    onNavigateToNotifications: () -> Unit,
    authViewModel: AuthViewModel,
    pantryViewModel: PantryViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val authState by authViewModel.authState.collectAsState()
    val currentUser = (authState as? AuthState.Authenticated)?.user
    val pantryUiState by pantryViewModel.uiState.collectAsState()

    // Sample data
    val expiringItems = remember {
        listOf(
            FoodItem(
                objectId = "1",
                name = "鲜牛奶",
                quantity = "1L",
                category = FoodCategory.DAIRY,
                daysUntilExpiry = 1,
                imageUrl = "https://images.unsplash.com/photo-1550583724-b2692b85b150?w=400"
            ),
            FoodItem(
                objectId = "2",
                name = "菠菜",
                quantity = "200g",
                category = FoodCategory.VEGETABLE,
                daysUntilExpiry = 2,
                imageUrl = "https://images.unsplash.com/photo-1576045057995-568f588f82fb?w=400"
            ),
            FoodItem(
                objectId = "3",
                name = "小番茄",
                quantity = "300g",
                category = FoodCategory.VEGETABLE,
                daysUntilExpiry = 3,
                imageUrl = "https://images.unsplash.com/photo-1546470427-227c7068d40a?w=400"
            )
        )
    }

    val dailyRecipe = remember {
        Recipe(
            objectId = "1",
            name = "奶油菠菜意面",
            description = "完美消耗即将过期的菠菜和鲜牛奶。只需15分钟，美味即可上桌。",
            imageUrl = "https://images.unsplash.com/photo-1621996346565-e3dbc646d9a9?w=800",
            cookingTime = 15,
            calories = 450,
            difficulty = Difficulty.EASY,
            isZeroWaste = true,
            matchPercentage = 100
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header with real user data
        DashboardHeader(
            user = currentUser,
            onNavigateToNotifications = onNavigateToNotifications
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 100.dp)
        ) {
            // Feature Entry Grid
            FeatureEntryGrid(
                pantryUiState = pantryUiState,
                onScanClick = onNavigateToScan,
                onPantryClick = onNavigateToPantry,
                onAiMatchClick = onNavigateToRecipeMatching
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Waste Reduction Stats
            WasteReductionCard()

            Spacer(modifier = Modifier.height(24.dp))

            // Expiring Soon Section
            ExpiringSoonSection(
                items = expiringItems,
                onItemClick = { /* TODO */ },
                onUseNow = { /* TODO */ }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Daily Inspiration Section
            DailyInspirationSection(
                recipe = dailyRecipe,
                onRecipeClick = { onNavigateToRecipeDetail(dailyRecipe.objectId) },
                onStartCooking = { onNavigateToRecipeDetail(dailyRecipe.objectId) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tip Card
            TipCard(
                title = "主厨小贴士",
                content = "将多余的牛奶冷冻成冰块，制作奶昔或冰拿铁时风味更佳！",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun DashboardHeader(
    user: User?,
    onNavigateToNotifications: () -> Unit
) {
    val greeting = remember {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "早安"
            in 12..17 -> "午安"
            else -> "晚安"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding() // Added to fix the "too high" issue mentioned earlier
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (!user?.avatarUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = user?.avatarUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column {
                Text(
                    text = "NutriFlow · 膳流智控",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$greeting，${user?.nickname?.ifBlank { user.username } ?: "主厨"}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Notification button with badge
        Box {
            IconButton(
                onClick = onNavigateToNotifications,
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "通知",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            
            // Unread badge
            val unreadCount = 2 // TODO: Get from ViewModel
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(16.dp)
                        .background(StatusRed, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.8f
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureEntryGrid(
    pantryUiState: PantryUiState,
    onScanClick: () -> Unit,
    onPantryClick: () -> Unit,
    onAiMatchClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(208.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Scan button - large
        FeatureEntryCard(
            title = "去扫描",
            subtitle = "食材录入",
            icon = Icons.Default.CenterFocusStrong,
            onClick = onScanClick,
            isPrimary = true,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pantry button
            Card(
                onClick = onPantryClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "查库存",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${pantryUiState.foodItems.size} 件物品",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // AI Match button
            Card(
                onClick = onAiMatchClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF111813)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "吃什么",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "AI 智能配菜",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
private fun WasteReductionCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = StatusGreen.copy(alpha = 0.1f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = null,
                        tint = StatusGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = "本周浪费减少",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "1.2 kg",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "≈ 节省 ¥24.5",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            TextButton(onClick = { /* TODO */ }) {
                Text(
                    text = "查看详情",
                    style = MaterialTheme.typography.labelMedium,
                    color = Primary
                )
            }
        }
    }
}

@Composable
private fun ExpiringSoonSection(
    items: List<FoodItem>,
    onItemClick: (FoodItem) -> Unit,
    onUseNow: (FoodItem) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(StatusRed, CircleShape)
                )
                Text(
                    text = "急需处理",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            TextButton(onClick = { /* TODO */ }) {
                Text(
                    text = "全部 (${items.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items.forEach { item ->
                ExpiringFoodCard(
                    foodItem = item,
                    onClick = { onItemClick(item) },
                    onUseNow = { onUseNow(item) }
                )
            }
        }
    }
}

@Composable
private fun DailyInspirationSection(
    recipe: Recipe,
    onRecipeClick: () -> Unit,
    onStartCooking: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text(
            text = "每日灵感",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        DailyRecipeCard(
            recipe = recipe,
            onClick = onRecipeClick,
            onStartCooking = onStartCooking
        )
    }
}
