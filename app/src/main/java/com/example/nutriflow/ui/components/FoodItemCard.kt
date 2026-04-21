package com.example.nutriflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.nutriflow.data.model.ExpiryStatus
import com.example.nutriflow.data.model.FoodItem
import com.example.nutriflow.ui.theme.*

/**
 * 食材卡片组件 - 用于库存列表
 * 优化后的设计，参考HTML原型
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodItemCard(
    foodItem: FoodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onQuantityChange: ((String) -> Unit)? = null,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(
            2.dp,
            Primary
        ) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp, 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // 左侧内容区
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 过期状态标签
                ExpiryBadge(
                    daysUntilExpiry = foodItem.daysUntilExpiry,
                    status = foodItem.expiryStatus
                )

                // 食材名称
                Text(
                    text = foodItem.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // 数量步进器（仅在选择模式关闭且提供了回调时显示）
                if (!isSelectionMode && onQuantityChange != null) {
                    QuantityStepper(
                        quantity = foodItem.quantity,
                        onQuantityChange = onQuantityChange
                    )
                } else if (isSelectionMode) {
                    // 选择模式显示复选框
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Circle,
                            contentDescription = if (isSelected) "取消选择" else "选择",
                            tint = if (isSelected) Primary else TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = foodItem.quantity,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // 普通模式，没有步进器时只显示数量
                    Text(
                        text = foodItem.quantity,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 类别标签
                CategoryTag(category = foodItem.category.displayName)
            }

            // 右侧图标操作区
            if (!isSelectionMode) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // 编辑按钮
                    if (onEdit != null) {
                        ActionIconButton(
                            icon = Icons.Outlined.Edit,
                            contentDescription = "编辑",
                            onClick = onEdit,
                            tint = TextSecondary
                        )
                    }

                    // 删除按钮
                    if (onDelete != null) {
                        ActionIconButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = "删除",
                            onClick = onDelete,
                            tint = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * 过期状态徽章
 */
@Composable
fun ExpiryBadge(
    daysUntilExpiry: Int,
    status: ExpiryStatus,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor, text) = when (status) {
        ExpiryStatus.EXPIRED -> Triple(
            StatusRed.copy(alpha = 0.1f),
            StatusRed,
            "今日过期"
        )
        ExpiryStatus.CRITICAL -> Triple(
            StatusRed.copy(alpha = 0.1f),
            StatusRed,
            "剩余 $daysUntilExpiry 天"
        )
        ExpiryStatus.WARNING -> Triple(
            StatusOrange.copy(alpha = 0.1f),
            StatusOrange,
            "剩余 $daysUntilExpiry 天"
        )
        ExpiryStatus.FRESH -> Triple(
            Primary.copy(alpha = 0.1f),
            Primary,
            "剩余 $daysUntilExpiry 天"
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(textColor)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}

/**
 * 分类标签
 */
@Composable
fun CategoryTag(
    category: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Primary.copy(alpha = 0.1f)
    ) {
        Text(
            text = category,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = PrimaryDark
        )
    }
}

/**
 * 即将过期食材卡片 - 用于首页横向滚动
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiringFoodCard(
    foodItem: FoodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onUseNow: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.width(160.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Image with expiry badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(8.dp)
            ) {
                AsyncImage(
                    model = foodItem.imageUrl,
                    contentDescription = foodItem.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )

                // Expiry badge overlay
                val badgeColor = when (foodItem.expiryStatus) {
                    ExpiryStatus.EXPIRED, ExpiryStatus.CRITICAL -> StatusRed
                    ExpiryStatus.WARNING -> StatusOrange
                    else -> Primary
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    shape = RoundedCornerShape(50),
                    color = badgeColor
                ) {
                    Text(
                        text = "剩 ${foodItem.daysUntilExpiry} 天",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            // Content
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = foodItem.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "建议：${getSuggestion(foodItem)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Button(
                    onClick = onUseNow,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary.copy(alpha = 0.1f),
                        contentColor = Primary
                    ),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(
                        text = "立即食用",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

fun getSuggestion(foodItem: FoodItem): String {
    return when (foodItem.category.displayName) {
        "乳制品" -> "早餐/奶昔"
        "蔬菜" -> "沙拉/清炒"
        "水果" -> "直接食用/果汁"
        "肉类" -> "快炒/炖煮"
        else -> "尽快��用"
    }
}

/**
 * 数量解析数据类
 */
data class ParsedQuantity(
    val value: Double,
    val unit: String,
    val originalText: String
)

/**
 * 解析quantity字符串，提取数值和单位
 * 支持格式： "500g", "12 枚", "1.5kg", "3个", "10"
 */
fun parseQuantity(quantity: String): ParsedQuantity {
    val trimmed = quantity.trim()

    // 匹配数字（支持小数和整数）
    val numberPattern = """(\d+\.?\d*)""".toRegex()
    val match = numberPattern.find(trimmed)

    val value = match?.groupValues?.get(1)?.toDoubleOrNull() ?: 1.0

    // 提取单位（数字后面的部分）
    val unit = if (match != null) {
        trimmed.substring(match.range.last + 1).trim()
    } else {
        ""
    }

    return ParsedQuantity(value, unit, trimmed)
}

/**
 * 将数值和单位格式化为quantity字符串
 */
fun formatQuantity(value: Double, unit: String): String {
    // 如果是整数，不显示小数点
    val displayValue = if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        value.toString()
    }
    return if (unit.isNotEmpty()) {
        "$displayValue$unit"
    } else {
        displayValue
    }
}

/**
 * 数量步进器组件
 * 根据HTML设计实现的美化步进器
 *
 * @param quantity 当前数量字符串
 * @param onQuantityChange 数量变化回调
 * @param modifier 修饰符
 * @param step 步进值，默认为1
 */
@Composable
fun QuantityStepper(
    quantity: String,
    onQuantityChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    step: Double = 1.0
) {
    val parsed = remember(quantity) { parseQuantity(quantity) }
    var currentValue by remember { mutableDoubleStateOf(parsed.value) }

    LaunchedEffect(quantity) {
        currentValue = parseQuantity(quantity).value
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // 减号按钮
        StepperButton(
            icon = Icons.Outlined.Remove,
            onClick = {
                val newValue = (currentValue - step).coerceAtLeast(0.0)
                currentValue = newValue
                onQuantityChange(formatQuantity(newValue, parsed.unit))
            },
            tint = if (currentValue > 0) TextSecondary else TextSecondary.copy(alpha = 0.3f)
        )

        // 数值显示
        Text(
            text = if (currentValue == currentValue.toLong().toDouble()) {
                currentValue.toLong().toString()
            } else {
                currentValue.toString()
            },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .widthIn(min = 40.dp)
                .padding(horizontal = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        // 加号按钮
        StepperButton(
            icon = Icons.Outlined.Add,
            onClick = {
                val newValue = currentValue + step
                currentValue = newValue
                onQuantityChange(formatQuantity(newValue, parsed.unit))
            },
            tint = TextSecondary
        )
    }
}

/**
 * 步进器按钮组件
 */
@Composable
private fun StepperButton(
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * 图标按钮组件 - 用于编辑/删除操作
 */
@Composable
private fun ActionIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextSecondary
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(24.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}
