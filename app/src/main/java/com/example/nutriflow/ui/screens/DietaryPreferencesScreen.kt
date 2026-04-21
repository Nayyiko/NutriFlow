package com.example.nutriflow.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.nutriflow.data.model.*
import com.example.nutriflow.ui.components.*
import com.example.nutriflow.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DietaryPreferencesScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var highProtein by remember { mutableStateOf(true) }
    var lowSalt by remember { mutableStateOf(true) }
    var ketoMode by remember { mutableStateOf(false) }
    
    // Taste preferences (0-100 scale)
    var sourPreference by remember { mutableFloatStateOf(65f) }
    var sweetPreference by remember { mutableFloatStateOf(45f) }
    var bitterPreference by remember { mutableFloatStateOf(30f) }
    var spicyPreference by remember { mutableFloatStateOf(80f) }
    var saltyPreference by remember { mutableFloatStateOf(55f) }
    var umamiPreference by remember { mutableFloatStateOf(90f) }

    val blacklistedItems = remember {
        mutableStateListOf("香菜", "生姜", "蘑菇")
    }
    
    var newBlacklistItem by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "用户膳食偏好",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBackIosNew, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background
            ) {
                PrimaryActionButton(
                    text = "更新我的膳食模型",
                    onClick = { onNavigateBack() },
                    icon = Icons.Default.Save,
                    modifier = Modifier
                        .padding(24.dp)
                        .navigationBarsPadding()
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 80.dp)
        ) {
            // User profile section
            UserProfileSection()

            Spacer(modifier = Modifier.height(24.dp))

            // Taste model section
            TasteModelSection(
                sourPreference = sourPreference,
                sweetPreference = sweetPreference,
                bitterPreference = bitterPreference,
                spicyPreference = spicyPreference,
                saltyPreference = saltyPreference,
                umamiPreference = umamiPreference
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Health modes section
            HealthModesSection(
                highProtein = highProtein,
                onHighProteinChange = { highProtein = it },
                lowSalt = lowSalt,
                onLowSaltChange = { lowSalt = it },
                ketoMode = ketoMode,
                onKetoModeChange = { ketoMode = it }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Blacklist section
            BlacklistSection(
                items = blacklistedItems,
                onRemoveItem = { blacklistedItems.remove(it) },
                onAddItem = { 
                    if (it.isNotBlank() && !blacklistedItems.contains(it)) {
                        blacklistedItems.add(it)
                    }
                },
                searchText = newBlacklistItem,
                onSearchTextChange = { newBlacklistItem = it }
            )
        }
    }
}

@Composable
private fun UserProfileSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Primary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = Primary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "yucc",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "正在优化您的零浪费算法模型",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = 0.85f,
                modifier = Modifier
                    .width(96.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = Primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )
            Text(
                text = "完成度 85%",
                style = MaterialTheme.typography.labelSmall,
                color = Primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TasteModelSection(
    sourPreference: Float,
    sweetPreference: Float,
    bitterPreference: Float,
    spicyPreference: Float,
    saltyPreference: Float,
    umamiPreference: Float
) {
    val tasteData = listOf(
        "酸" to sourPreference / 100f,
        "甜" to sweetPreference / 100f,
        "苦" to bitterPreference / 100f,
        "辣" to spicyPreference / 100f,
        "咸" to saltyPreference / 100f,
        "鲜" to umamiPreference / 100f
    )
    
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp)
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
                        imageVector = Icons.Default.Insights,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "味觉模型",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Primary.copy(alpha = 0.1f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Primary.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = "均衡模型",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Radar Chart
            TasteRadarChart(
                data = tasteData,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "主要偏好",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "鲜味 +12%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = " ▲",
                                style = MaterialTheme.typography.labelSmall,
                                color = Primary
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "优化建议",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "控糖模式",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TasteRadarChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    val primaryColor = Primary
    val labelColor = TextSecondary
    
    Canvas(modifier = modifier) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val radius = (size.minDimension / 2) * 0.75f
        val angleStep = 360f / data.size
        val startAngle = -90f // Start from top
        
        // Draw grid circles (3 levels)
        for (level in 1..3) {
            val levelRadius = radius * (level / 3f)
            drawCircle(
                color = labelColor.copy(alpha = 0.15f),
                radius = levelRadius,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        
        // Draw axis lines
        data.forEachIndexed { index, _ ->
            val angle = Math.toRadians((startAngle + angleStep * index).toDouble())
            val endX = centerX + (radius * cos(angle)).toFloat()
            val endY = centerY + (radius * sin(angle)).toFloat()
            
            drawLine(
                color = labelColor.copy(alpha = 0.2f),
                start = Offset(centerX, centerY),
                end = Offset(endX, endY),
                strokeWidth = 1.dp.toPx()
            )
        }
        
        // Draw data polygon
        val dataPath = Path().apply {
            data.forEachIndexed { index, (_, value) ->
                val angle = Math.toRadians((startAngle + angleStep * index).toDouble())
                val pointRadius = radius * value
                val x = centerX + (pointRadius * cos(angle)).toFloat()
                val y = centerY + (pointRadius * sin(angle)).toFloat()
                
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        
        // Fill
        drawPath(
            path = dataPath,
            color = primaryColor.copy(alpha = 0.25f)
        )
        
        // Stroke
        drawPath(
            path = dataPath,
            color = primaryColor,
            style = Stroke(width = 2.dp.toPx())
        )
        
        // Draw data points
        data.forEachIndexed { index, (_, value) ->
            val angle = Math.toRadians((startAngle + angleStep * index).toDouble())
            val pointRadius = radius * value
            val x = centerX + (pointRadius * cos(angle)).toFloat()
            val y = centerY + (pointRadius * sin(angle)).toFloat()
            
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
        
        // Draw labels
        data.forEachIndexed { index, (label, _) ->
            val angle = Math.toRadians((startAngle + angleStep * index).toDouble())
            val labelRadius = radius * 1.2f
            val x = centerX + (labelRadius * cos(angle)).toFloat()
            val y = centerY + (labelRadius * sin(angle)).toFloat()
            
            drawContext.canvas.nativeCanvas.drawText(
                label,
                x,
                y + 12,
                android.graphics.Paint().apply {
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 14.dp.toPx()
                    color = android.graphics.Color.parseColor("#8E8E93")
                    isFakeBoldText = true
                }
            )
        }
    }
}

@Composable
private fun HealthModesSection(
    highProtein: Boolean,
    onHighProteinChange: (Boolean) -> Unit,
    lowSalt: Boolean,
    onLowSaltChange: (Boolean) -> Unit,
    ketoMode: Boolean,
    onKetoModeChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MonitorHeart,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "健康模式",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        HealthModeCard(
            icon = Icons.Default.FitnessCenter,
            title = "高蛋白",
            subtitle = "目标: 140克 / 每日",
            isEnabled = highProtein,
            onToggle = onHighProteinChange
        )

        Spacer(modifier = Modifier.height(8.dp))

        HealthModeCard(
            icon = Icons.Default.WaterDrop,
            title = "低盐",
            subtitle = "预防高血压及水分滞留",
            isEnabled = lowSalt,
            onToggle = onLowSaltChange
        )

        Spacer(modifier = Modifier.height(8.dp))

        HealthModeCard(
            icon = Icons.Default.EnergySavingsLeaf,
            title = "生酮模式",
            subtitle = "高脂肪，极低碳水",
            isEnabled = ketoMode,
            onToggle = onKetoModeChange,
            isDisabled = false
        )
    }
}

@Composable
private fun HealthModeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    isDisabled: Boolean = false
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isDisabled) Modifier else Modifier)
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
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (isDisabled) MaterialTheme.colorScheme.surfaceVariant
                                   else Primary.copy(alpha = 0.1f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDisabled) TextSecondary else Primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDisabled) TextSecondary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                enabled = !isDisabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Primary,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlacklistSection(
    items: List<String>,
    onRemoveItem: (String) -> Unit,
    onAddItem: (String) -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Block,
                contentDescription = null,
                tint = StatusRed,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "忌口 / 黑名单",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items.forEach { item ->
                        BlacklistChip(
                            text = item,
                            onRemove = { onRemoveItem(item) },
                            isHighPriority = item == "香菜" || item == "生姜"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = searchText,
                    onValueChange = onSearchTextChange,
                    placeholder = { Text("搜索并添加不喜欢的食材...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary)
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (searchText.isNotBlank()) {
                                    onAddItem(searchText)
                                    onSearchTextChange("")
                                }
                            },
                            modifier = Modifier
                                .size(28.dp)
                                .background(Primary, RoundedCornerShape(8.dp))
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "添加",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "以上食材将自动从食谱建议和智能购物清单中过滤。",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun BlacklistChip(
    text: String,
    onRemove: () -> Unit,
    isHighPriority: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isHighPriority) StatusRed.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isHighPriority) StatusRed.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isHighPriority) StatusRed else TextSecondary
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "移除",
                    modifier = Modifier.size(14.dp),
                    tint = if (isHighPriority) StatusRed else TextSecondary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DietaryPreferencesScreenPreview() {
    NutriFlowTheme {
        DietaryPreferencesScreen(onNavigateBack = {})
    }
}
