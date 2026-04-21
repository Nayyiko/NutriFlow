package com.example.nutriflow.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nutriflow.data.model.*
import com.example.nutriflow.ui.theme.*

// Dark theme colors for achievements
private val DarkBackground = Color(0xFF0A0F0B)
private val DarkCard = Color(0xFF121A14)
private val CardBorder = Color(0xFF1E2920)
private val PremiumGold = Color(0xFFD4AF37)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    
    // Sample achievements data
    val upcomingAchievements = remember {
        listOf(
            AchievementProgress("蔬菜达人", "再制作 5 顿素食餐点解锁", Icons.Default.Spa, 0.6f, false),
            AchievementProgress("百菜大厨", "已烹饪 88/100 道菜品", Icons.Default.Restaurant, 0.88f, true),
            AchievementProgress("分享家", "向社区分享 3 个食谱", Icons.Default.Share, 0f, false),
            AchievementProgress("探索更多", "解锁新成就以查看", Icons.Default.AddCircleOutline, 0f, false, isPlaceholder = true)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "主厨成就里程碑",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBackIosNew, 
                            contentDescription = "返回",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Share */ }) {
                        Icon(
                            Icons.Outlined.Share, 
                            contentDescription = "分享",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground.copy(alpha = 0.8f)
                )
            )
        },
        containerColor = DarkBackground,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Featured Achievement Hero Card
            FeaturedAchievementCard()

            Spacer(modifier = Modifier.height(16.dp))

            // Chef Level Card
            ChefLevelCard()

            Spacer(modifier = Modifier.height(24.dp))

            // Upcoming Achievements Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "即将达成",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "查看全部",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Primary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Achievement Grid - 2 columns
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (i in upcomingAchievements.indices step 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        UpcomingAchievementCard(
                            achievement = upcomingAchievements[i],
                            modifier = Modifier.weight(1f)
                        )
                        if (i + 1 < upcomingAchievements.size) {
                            UpcomingAchievementCard(
                                achievement = upcomingAchievements[i + 1],
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

data class AchievementProgress(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val progress: Float,
    val isNearComplete: Boolean,
    val isPlaceholder: Boolean = false
)

@Composable
private fun FeaturedAchievementCard() {
    // Animation for glow effect
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(listOf(CardBorder, CardBorder))
        )
    ) {
        Column {
            // Hero section with progress ring
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0D1A10), Color(0xFF122418))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Glow effect
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .background(
                            Primary.copy(alpha = glowAlpha),
                            CircleShape
                        )
                        .blur(60.dp)
                )

                // Progress ring
                Box(
                    modifier = Modifier
                        .size(224.dp)
                        .border(
                            width = 1.5.dp,
                            color = Primary.copy(alpha = 0.3f),
                            shape = CircleShape
                        )
                        .background(Color.Black.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Inner ring
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .border(
                                width = 4.dp,
                                brush = Brush.sweepGradient(
                                    listOf(Primary, Primary.copy(alpha = 0.6f), Primary)
                                ),
                                shape = CircleShape
                            )
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = Primary
                        )
                        Text(
                            text = "7",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                        Text(
                            text = "连续7天",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f),
                            letterSpacing = 2.sp
                        )
                    }
                }

                // Badge at bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp)
                        .fillMaxWidth()
                        .background(
                            Color.Black.copy(alpha = 0.6f),
                            RoundedCornerShape(16.dp)
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.1f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = PremiumGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "零浪费里程碑",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Primary.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = "全球前 5%",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Primary,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            // Info section
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "NUTRIFLOW · 膳流智控",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.4f),
                        letterSpacing = 2.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "零浪费传奇达人",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "太棒了！您正在通过智能管理减少食物浪费，保持这一连胜纪录。",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = Primary.copy(alpha = 0.9f),
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { /* Share */ },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = Color(0xFF050A06)
                        )
                    ) {
                        Text(
                            text = "分享成就",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { /* Info */ },
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.1f))
                            )
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "信息"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChefLevelCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(listOf(CardBorder, CardBorder))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "主厨等级",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = PremiumGold.copy(alpha = 0.2f),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(PremiumGold.copy(alpha = 0.3f), PremiumGold.copy(alpha = 0.3f))
                            )
                        )
                    ) {
                        Text(
                            text = "等级 24",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PremiumGold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "再完成 12 次健康烹饪即可升级",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            OutlinedButton(
                onClick = { /* Leaderboard */ },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Primary
                ),
                border = ButtonDefaults.outlinedButtonBorder.copy(
                    brush = Brush.linearGradient(
                        listOf(Primary.copy(alpha = 0.2f), Primary.copy(alpha = 0.2f))
                    )
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "排行榜",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UpcomingAchievementCard(
    achievement: AchievementProgress,
    modifier: Modifier = Modifier
) {
    val opacity = if (achievement.isPlaceholder) 0.4f else 1f

    Column(
        modifier = modifier
    ) {
        // Icon square
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(
                    Color.White.copy(alpha = if (achievement.isPlaceholder) 0.02f else 0.03f),
                    RoundedCornerShape(24.dp)
                )
                .border(
                    1.dp,
                    CardBorder,
                    RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Gradient overlay
            if (!achievement.isPlaceholder) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                            ),
                            RoundedCornerShape(24.dp)
                        )
                )
            }

            Icon(
                imageVector = achievement.icon,
                contentDescription = null,
                modifier = Modifier.size(if (achievement.isPlaceholder) 40.dp else 64.dp),
                tint = if (achievement.isNearComplete) 
                    Primary.copy(alpha = 0.3f) 
                else 
                    Color.White.copy(alpha = 0.1f * opacity)
            )

            // Lock or sync indicator
            if (!achievement.isPlaceholder) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .background(
                            if (achievement.isNearComplete) Primary.copy(alpha = 0.2f)
                            else Color.Black.copy(alpha = 0.6f),
                            CircleShape
                        )
                        .border(
                            1.dp,
                            if (achievement.isNearComplete) Primary.copy(alpha = 0.3f)
                            else Color.White.copy(alpha = 0.1f),
                            CircleShape
                        )
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = if (achievement.isNearComplete) Icons.Default.Sync else Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (achievement.isNearComplete) Primary else Color.White.copy(alpha = 0.3f)
                    )
                }
            }

            // Progress bar at bottom
            if (achievement.progress > 0f && !achievement.isPlaceholder) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            Color.White.copy(alpha = 0.1f),
                            RoundedCornerShape(2.dp)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(achievement.progress)
                            .background(
                                if (achievement.isNearComplete) Primary
                                else Primary.copy(alpha = 0.4f),
                                RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Title and progress
        if (achievement.isNearComplete && achievement.progress > 0f) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = achievement.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = opacity)
                )
                Text(
                    text = "${(achievement.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
            }
        } else {
            Text(
                text = achievement.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = if (achievement.isPlaceholder) 0.4f else 0.9f * opacity)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = achievement.description,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = if (achievement.isPlaceholder) 0.2f else 0.4f),
            lineHeight = 16.sp
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AchievementsScreenPreview() {
    NutriFlowTheme {
        AchievementsScreen(onNavigateBack = {})
    }
}
