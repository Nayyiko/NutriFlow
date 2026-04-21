package com.example.nutriflow.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nutriflow.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionReportScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    
    // Animation triggers - restart on every composition
    var animationTrigger by remember { mutableStateOf(0) }
    
    LaunchedEffect(Unit) {
        animationTrigger++
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "2026年1月家庭营养报告",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBackIosNew, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { /* Share */ }) {
                        Icon(Icons.Outlined.Share, contentDescription = "分享")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Overview header
            Column(
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                Text(
                    text = "家庭报告概览",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                val reportText = buildAnnotatedString {
                    append("本月表现出色！您的家庭资源利用效率比12月提升了 ")
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = Primary)) {
                        append("14.2%")
                    }
                    append("。")
                }
                
                Text(
                    text = reportText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stats cards row with animations
            AnimatedStatsRow(animationTrigger = animationTrigger)

            Spacer(modifier = Modifier.height(24.dp))

            // Nutrition Trend Section with animated chart
            AnimatedNutritionTrendSection(animationTrigger = animationTrigger)

            Spacer(modifier = Modifier.height(24.dp))

            // Nutrient Breakdown Section with animated progress
            AnimatedNutrientBreakdownSection(animationTrigger = animationTrigger)

            Spacer(modifier = Modifier.height(24.dp))

            // Tips Card
            TipsCardNew()

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun AnimatedStatsRow(animationTrigger: Int) {
    // Animated values
    val savingsValue by animateIntAsState(
        targetValue = if (animationTrigger > 0) 428 else 0,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "savings"
    )
    
    val wasteValue by animateFloatAsState(
        targetValue = if (animationTrigger > 0) 1.2f else 0f,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "waste"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Savings card
        AnimatedStatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.Payments,
            iconColor = Primary,
            label = "已节省",
            value = "¥$savingsValue",
            change = "+12%",
            changeColor = Primary,
            isPositive = true
        )

        // Waste reduction card
        AnimatedStatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.DeleteSweep,
            iconColor = AccentOrange,
            label = "减少浪费",
            value = "-${String.format("%.1f", wasteValue)}kg",
            change = "-8%",
            changeColor = AccentOrange,
            isPositive = false
        )
    }
}

@Composable
private fun AnimatedStatCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    change: String,
    changeColor: Color,
    isPositive: Boolean
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                    contentDescription = null,
                    tint = changeColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "比上月 $change",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = changeColor
                )
            }
        }
    }
}

@Composable
private fun AnimatedNutritionTrendSection(animationTrigger: Int) {
    // Animated percentage
    val weeklyIndex by animateIntAsState(
        targetValue = if (animationTrigger > 0) 84 else 0,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "weekly_index"
    )
    
    val growthValue by animateFloatAsState(
        targetValue = if (animationTrigger > 0) 5.2f else 0f,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "growth"
    )

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "营养摄入趋势",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Header with animated values
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "每周平均指数",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "$weeklyIndex%",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Primary.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "目标: 80%+",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Primary,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+${String.format("%.1f", growthValue)}% 增长",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Animated line chart
                AnimatedLineChart(
                    animationTrigger = animationTrigger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Week labels
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("W1", "W2", "W3", "W4").forEach { week ->
                        Text(
                            text = week,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary,
                            letterSpacing = (-0.5).sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedLineChart(
    animationTrigger: Int,
    modifier: Modifier = Modifier
) {
    val primaryColor = Primary
    
    // Animate the chart drawing from 0 to 1
    val animatedProgress by animateFloatAsState(
        targetValue = if (animationTrigger > 0) 1f else 0f,
        animationSpec = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
        label = "chart_progress"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val padding = 20.dp.toPx()

        // Data points (normalized 0-1)
        val dataPoints = listOf(0.2f, 0.7f, 0.5f, 0.85f)
        
        val stepX = (width - 2 * padding) / (dataPoints.size - 1)

        // Draw grid lines
        for (i in 0..4) {
            val y = padding + (height - 2 * padding) * (1 - i / 4f)
            drawLine(
                color = Color.Gray.copy(alpha = 0.1f),
                start = Offset(padding, y),
                end = Offset(width - padding, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Calculate how many points to draw based on animation progress
        val numPointsToDraw = (dataPoints.size * animatedProgress).toInt().coerceIn(1, dataPoints.size)
        val lastPointProgress = (dataPoints.size * animatedProgress) % 1

        // Draw gradient fill
        val fillPath = Path().apply {
            moveTo(padding, height - padding)
            
            for (i in 0 until numPointsToDraw) {
                val x = padding + stepX * i
                val y = padding + (height - 2 * padding) * (1 - dataPoints[i])
                lineTo(x, y)
            }
            
            // If animating between points, draw partial line
            if (numPointsToDraw < dataPoints.size && lastPointProgress > 0) {
                val prevIndex = numPointsToDraw - 1
                val nextIndex = numPointsToDraw
                val prevX = padding + stepX * prevIndex
                val prevY = padding + (height - 2 * padding) * (1 - dataPoints[prevIndex])
                val nextX = padding + stepX * nextIndex
                val nextY = padding + (height - 2 * padding) * (1 - dataPoints[nextIndex])
                val currentX = prevX + (nextX - prevX) * lastPointProgress
                val currentY = prevY + (nextY - prevY) * lastPointProgress
                lineTo(currentX, currentY)
                lineTo(currentX, height - padding)
            } else {
                val lastX = padding + stepX * (numPointsToDraw - 1)
                lineTo(lastX, height - padding)
            }
            
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.2f),
                    primaryColor.copy(alpha = 0f)
                )
            )
        )

        // Draw line
        val linePath = Path().apply {
            for (i in 0 until numPointsToDraw) {
                val x = padding + stepX * i
                val y = padding + (height - 2 * padding) * (1 - dataPoints[i])
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            
            if (numPointsToDraw < dataPoints.size && lastPointProgress > 0) {
                val prevIndex = numPointsToDraw - 1
                val nextIndex = numPointsToDraw
                val prevX = padding + stepX * prevIndex
                val prevY = padding + (height - 2 * padding) * (1 - dataPoints[prevIndex])
                val nextX = padding + stepX * nextIndex
                val nextY = padding + (height - 2 * padding) * (1 - dataPoints[nextIndex])
                val currentX = prevX + (nextX - prevX) * lastPointProgress
                val currentY = prevY + (nextY - prevY) * lastPointProgress
                lineTo(currentX, currentY)
            }
        }

        drawPath(
            path = linePath,
            color = primaryColor,
            style = Stroke(
                width = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Draw points
        for (i in 0 until numPointsToDraw) {
            val x = padding + stepX * i
            val y = padding + (height - 2 * padding) * (1 - dataPoints[i])
            drawCircle(
                color = primaryColor,
                radius = 6.dp.toPx(),
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun AnimatedNutrientBreakdownSection(animationTrigger: Int) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "营养成分拆解",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "查看详情",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Primary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Animated progress bars
        val nutrients = listOf(
            NutrientData("蛋白质", 0.92f, Primary),
            NutrientData("膳食纤维", 0.68f, AccentOrange),
            NutrientData("维生素", 0.85f, Primary)
        )

        nutrients.forEachIndexed { index, nutrient ->
            AnimatedNutrientProgressBar(
                name = nutrient.name,
                targetProgress = nutrient.progress,
                color = nutrient.color,
                animationTrigger = animationTrigger,
                delayMillis = index * 200
            )
            if (index < nutrients.lastIndex) {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private data class NutrientData(
    val name: String,
    val progress: Float,
    val color: Color
)

@Composable
private fun AnimatedNutrientProgressBar(
    name: String,
    targetProgress: Float,
    color: Color,
    animationTrigger: Int,
    delayMillis: Int
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (animationTrigger > 0) targetProgress else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            delayMillis = delayMillis,
            easing = FastOutSlowInEasing
        ),
        label = "progress_$name"
    )

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(color.copy(alpha = 0.7f), color)
                        ),
                        shape = RoundedCornerShape(4.dp)
                    )
            )
        }
    }
}

@Composable
private fun TipsCardNew() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Primary.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Primary.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = "2月省钱小技巧",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "尝试增加谷物的批量采购量，预计可额外节省约 ¥50 并减少 200g 塑料包装浪费。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NutritionReportScreenPreview() {
    NutriFlowTheme {
        NutritionReportScreen(onNavigateBack = {})
    }
}
