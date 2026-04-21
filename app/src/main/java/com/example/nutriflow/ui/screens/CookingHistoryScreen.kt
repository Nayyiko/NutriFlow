package com.example.nutriflow.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.nutriflow.data.model.CookingHistory
import com.example.nutriflow.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookingHistoryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    cookingHistoryList: List<CookingHistory> = emptyList(),
    modifier: Modifier = Modifier
) {
    // Sample data for demo when list is empty
    val sampleHistory = remember {
        listOf(
            CookingHistory(
                objectId = "1",
                recipeId = "recipe1",
                recipeName = "西红柿炒鸡蛋",
                recipeImageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuAvEMecQN5TW21vzYydAxBjFVo0rWzP6Ujp5PKd_hODIHZvcoTphNGKEgPZQtnip9X8nAZ0uVBE7lIar6fimgrvczbGY7GGn8Z3VNLWG_4V6Z6h53qOdGP9YumY2dBVO_4qOtF9prQ5xNIhmNMh9a_DbNSiyh-UoeoTtvCsU0lxAkUp7Mo3-dD0nKQlEhrqubGABO3jPWdhCIFotYcYBZBsT8kjru4OGQHBNHHHiN4wcm_FWp-j5cWbyWXjnBYsp_FkluzV6Bs9Qkcu",
                cookingTime = 15,
                cookedAt = Date(),
                consumedIngredients = "鸡蛋 x2, 西红柿 x1"
            ),
            CookingHistory(
                objectId = "2",
                recipeId = "recipe2",
                recipeName = "田园时蔬沙拉",
                recipeImageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuA2snx2LRptaQ96zFdnwlXagrq1sNiISJ6O6hNDrJ2Vz-Ht2z57ykIh7qdwgG_S-ERZ4oNGzPV-exE_XqGqxPqF6bmuNXoA5Y47FOqn9Ei-s6zoah0Uc-Gs1fDJwZEf6maVyK-NIM4h5WC7UfGixMIyJY3CUTRBG2n6Zwn-m0d505mahhkrLiBD8mvrDhmYzpEJW7CgBdj45QeCD0dQOfHY1xVqvZHV62ARQ2VsoTlEU_VrEohE8RtWUZIrtqa8nQrW9e54cP2UlhIw",
                cookingTime = 8,
                cookedAt = Date(System.currentTimeMillis() - 4 * 60 * 60 * 1000), // 4 hours ago
                consumedIngredients = "生菜 x100g, 玉米 x50g"
            ),
            CookingHistory(
                objectId = "3",
                recipeId = "recipe3",
                recipeName = "柠檬香煎三文鱼",
                recipeImageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuAEGbdi7fS51rLkcO7rJmnLq2PRjg4srB8QhtzYlqjM7V_DA1GWCGQw3B5VUFjjIf6pkwNJ1Lq5SDGcumimXHkHL2BfLSFUOfoxb5rMW3mEaY4fRF1SaHufAyW9cCe_PyPJlfJa14SZOvVWT4xRAZhsOGqblD74zajZgMwgCQYp5uYEysIWPvZo4R3h_gNNOy_n4pWoL_POa8YSAo73ulTDIoBoijeb5aNpWusEHmE0E3-HAcLaQLSigShY1nVNv_LDs4H9BxXIrWLk",
                cookingTime = 25,
                cookedAt = Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000), // Yesterday
                consumedIngredients = "三文鱼 x200g, 柠檬 x0.5"
            )
        )
    }
    
    val historyToShow = if (cookingHistoryList.isEmpty()) sampleHistory else cookingHistoryList
    
    // Group by relative time labels
    val groupedHistory = remember(historyToShow) {
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        
        historyToShow.groupBy { history ->
            val historyDate = Calendar.getInstance().apply { time = history.cookedAt }
            when {
                isSameDay(historyDate, today) -> "今天"
                isSameDay(historyDate, yesterday) -> "昨天"
                else -> SimpleDateFormat("MM月dd日", Locale.CHINA).format(history.cookedAt)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "使用历史",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "返回", modifier = Modifier.size(28.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        if (historyToShow.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestaurantMenu,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = TextSecondary.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "暂无烹饪记录",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "开始烹饪食谱后，历史记录将显示在这里",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                groupedHistory.forEach { (dateLabel, historyItems) ->
                    item {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    
                    items(historyItems) { history ->
                        CookingHistoryCard(
                            history = history,
                            onRecookClick = { onNavigateToRecipeDetail(history.recipeId) },
                            isYesterday = dateLabel == "昨天"
                        )
                    }
                }

                // Bottom padding
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

@Composable
private fun CookingHistoryCard(
    history: CookingHistory,
    onRecookClick: () -> Unit,
    isYesterday: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Recipe image - larger and square
            AsyncImage(
                model = history.recipeImageUrl.ifEmpty { null },
                contentDescription = history.recipeName,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )

            // Info column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Title row with time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = history.recipeName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = SimpleDateFormat("HH:mm", Locale.CHINA).format(history.cookedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Cooking time
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = TextSecondary
                    )
                    Text(
                        text = "烹饪用时：${history.cookingTime}分钟",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Consumed ingredients + recook button row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Consumed ingredients badge
                    val consumedText = history.consumedIngredients.ifEmpty { "已消耗食材" }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isYesterday) 
                            MaterialTheme.colorScheme.surfaceVariant 
                        else 
                            Primary.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (isYesterday) TextSecondary else Primary
                            )
                            Text(
                                text = "已消耗：$consumedText",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = if (isYesterday) TextSecondary else Primary,
                                maxLines = 1
                            )
                        }
                    }

                    // Recook button
                    Button(
                        onClick = onRecookClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "再次烹饪",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CookingHistoryScreenPreview() {
    NutriFlowTheme {
        CookingHistoryScreen(
            onNavigateBack = {},
            onNavigateToRecipeDetail = {}
        )
    }
}
