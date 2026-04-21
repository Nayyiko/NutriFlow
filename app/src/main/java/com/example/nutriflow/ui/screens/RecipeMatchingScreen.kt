
package com.example.nutriflow.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.example.nutriflow.data.repository.QwenRepository
import com.example.nutriflow.data.repository.RecipeRepository
import com.example.nutriflow.ui.components.*
import com.example.nutriflow.ui.theme.*
import com.example.nutriflow.ui.viewmodel.PantryViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeMatchingScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    pantryViewModel: PantryViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    var selectedIngredients by remember { mutableStateOf(setOf<String>()) }
    var isGenerating by remember { mutableStateOf(false) }
    var generatedRecipes by remember { mutableStateOf<List<Recipe>>(emptyList()) }
    var isPreferencesExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val qwenRepository = remember { QwenRepository() }
    
    // Preference states
    var selectedCuisine by remember { mutableStateOf<String?>(null) }
    var selectedTaste by remember { mutableStateOf<String?>(null) }
    var selectedCookingMethod by remember { mutableStateOf<String?>(null) }
    var selectedMealType by remember { mutableStateOf("午餐") }
    var hasAppliance by remember { mutableStateOf<String?>(null) }
    
    // Preference options
    val cuisineOptions = listOf("中式", "西式", "日韩", "东南亚")
    val tasteOptions = listOf("川湘辣", "粤菜鲜", "清淡", "重口")
    val dietOptions = listOf("减脂", "增肌", "欺骗餐", "均衡")
    val cookingMethodOptions = listOf("快手菜(10分钟)", "煲汤", "凉拌", "烘焙")
    val applianceOptions = listOf("烤箱", "空气炸锅", "微波炉", "高压锅")
    val mealTypeOptions = listOf("早餐", "午餐", "晚餐", "加餐")

    // 从 ViewModel 获取用户的库存食材
    val pantryUiState by pantryViewModel.uiState.collectAsState()
    val availableIngredients = pantryUiState.foodItems

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "AI 智能配菜",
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
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // AI suggestion header
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Primary.copy(alpha = 0.1f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "选择食材，AI为您生成食谱",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "优先选择即将过期的食材",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Preference Settings Panel
            item {
                PreferenceSettingsPanel(
                    isExpanded = isPreferencesExpanded,
                    onExpandChange = { isPreferencesExpanded = it },
                    selectedCuisine = selectedCuisine,
                    onCuisineSelected = { selectedCuisine = if (selectedCuisine == it) null else it },
                    cuisineOptions = cuisineOptions,
                    selectedTaste = selectedTaste,
                    onTasteSelected = { selectedTaste = if (selectedTaste == it) null else it },
                    tasteOptions = tasteOptions,
                    selectedCookingMethod = selectedCookingMethod,
                    onCookingMethodSelected = { selectedCookingMethod = if (selectedCookingMethod == it) null else it },
                    cookingMethodOptions = cookingMethodOptions,
                    hasAppliance = hasAppliance,
                    onApplianceSelected = { hasAppliance = if (hasAppliance == it) null else it },
                    applianceOptions = applianceOptions,
                    selectedMealType = selectedMealType,
                    onMealTypeSelected = { selectedMealType = it },
                    mealTypeOptions = mealTypeOptions
                )
            }

            // Selection count and action button
            if (selectedIngredients.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "已选择 ${selectedIngredients.size} 种食材",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Button(
                            onClick = {
                                scope.launch {
                                    isGenerating = true
                                    
                                    // 构造 AI 偏好描述
                                    val preferences = buildString {
                                        if (selectedCuisine != null) append("菜系：$selectedCuisine ")
                                        if (selectedTaste != null) append("口味：$selectedTaste ")
                                        if (selectedCookingMethod != null) append("烹饪方式：$selectedCookingMethod ")
                                        if (hasAppliance != null) append("厨具：$hasAppliance ")
                                        append("用餐场景：$selectedMealType")
                                    }
                                    
                                    // 识别即将过期的已选食材
                                    val expiring = availableIngredients.filter { 
                                        selectedIngredients.contains(it.name) && it.daysUntilExpiry <= 3 
                                    }.map { it.name }
                                    
                                    // 调用 Qwen AI 接口
                                    val result = qwenRepository.recommendRecipes(
                                        availableIngredients = selectedIngredients.toList(),
                                        expiringIngredients = expiring,
                                        preferences = preferences
                                    )
                                    
                                    result.onSuccess { recommendations ->
                                        generatedRecipes = recommendations.map { rec ->
                                            Recipe(
                                                objectId = "ai_${rec.name.hashCode()}",
                                                name = rec.name,
                                                description = rec.description,
                                                cookingTime = rec.cookingTime,
                                                difficulty = when(rec.difficulty) {
                                                    "简单" -> Difficulty.EASY
                                                    "困难" -> Difficulty.HARD
                                                    else -> Difficulty.MEDIUM
                                                },
                                                ingredients = rec.ingredients.map { ingName ->
                                                    RecipeIngredient(
                                                        name = ingName,
                                                        quantity = "适量",
                                                        unit = "",
                                                        isInStock = selectedIngredients.contains(ingName)
                                                    )
                                                },
                                                imageUrl = "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=500", // 默认占位图
                                                matchPercentage = if (rec.ingredients.isEmpty()) 0 else {
                                                    val matched = rec.ingredients.count { selectedIngredients.contains(it) }
                                                    (matched * 100 / rec.ingredients.size)
                                                },
                                                calories = (150..500).random(),
                                                isZeroWaste = rec.usesExpiring,
                                                steps = if (rec.steps.isNotEmpty()) {
                                                    rec.steps.mapIndexed { index, stepDesc ->
                                                        CookingStep(index + 1, stepDesc)
                                                    }
                                                } else {
                                                    listOf(
                                                        CookingStep(1, "准备好所有食材：${rec.ingredients.joinToString("、")}。"),
                                                        CookingStep(2, "对食材进行基础处理，如洗净、切块等。"),
                                                        CookingStep(3, "根据个人口味加入调料进行烹饪。"),
                                                        CookingStep(4, "出锅装盘，趁热享用。")
                                                    )
                                                }
                                            ).also { 
                                                // 注册到全局仓库
                                                RecipeRepository.registerRecipe(it)
                                            }
                                        }
                                    }.onFailure {
                                        // TODO: 可以在这里添加错误提示
                                    }

                                    isGenerating = false
                                }
                            },
                            enabled = !isGenerating,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.Black,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("AI生成中...")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AI生成食谱")
                            }
                        }
                    }
                }
            }

            // Ingredient selection grid
            item {
                Text(
                    text = "我的库存食材 (${availableIngredients.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(availableIngredients) { ingredient ->
                IngredientSelectionCard(
                    ingredient = ingredient,
                    isSelected = selectedIngredients.contains(ingredient.name),
                    onSelectionChanged = { isSelected ->
                        selectedIngredients = if (isSelected) {
                            selectedIngredients + ingredient.name
                        } else {
                            selectedIngredients - ingredient.name
                        }
                    }
                )
            }

            // Generated recipes section
            if (generatedRecipes.isNotEmpty()) {
                item {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI 生成的食谱推荐",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${generatedRecipes.size} 个方案",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                items(generatedRecipes) { recipe ->
                    AiRecipeCard(
                        recipe = recipe,
                        onClick = { onNavigateToRecipeDetail(recipe.objectId) }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreferenceSettingsPanel(
    isExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    selectedCuisine: String?,
    onCuisineSelected: (String) -> Unit,
    cuisineOptions: List<String>,
    selectedTaste: String?,
    onTasteSelected: (String) -> Unit,
    tasteOptions: List<String>,
    selectedCookingMethod: String?,
    onCookingMethodSelected: (String) -> Unit,
    cookingMethodOptions: List<String>,
    hasAppliance: String?,
    onApplianceSelected: (String) -> Unit,
    applianceOptions: List<String>,
    selectedMealType: String,
    onMealTypeSelected: (String) -> Unit,
    mealTypeOptions: List<String>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Header - always visible
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandChange(!isExpanded) }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "偏好设置",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isExpanded) "点击折叠" else "设置口味、烹饪方式等偏好",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "折叠" else "展开",
                    tint = TextSecondary
                )
            }
            
            // Expandable content
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Divider()

                    // Meal Type (Single Select)
                    PreferenceSection(
                        title = "用餐场景",
                        icon = Icons.Default.WbSunny
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            mealTypeOptions.forEach { option ->
                                FilterChip(
                                    onClick = { onMealTypeSelected(option) },
                                    label = { Text(option, style = MaterialTheme.typography.labelMedium) },
                                    selected = selectedMealType == option,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Primary,
                                        selectedLabelColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                    
                    // Cuisine Type
                    PreferenceSection(
                        title = "菜系风味",
                        icon = Icons.Default.Restaurant
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(cuisineOptions) { option ->
                                FilterChip(
                                    onClick = { onCuisineSelected(option) },
                                    label = { Text(option, style = MaterialTheme.typography.labelMedium) },
                                    selected = selectedCuisine == option,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Primary,
                                        selectedLabelColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                            }
                            items(tasteOptions) { option ->
                                FilterChip(
                                    onClick = { onTasteSelected(option) },
                                    label = { Text(option, style = MaterialTheme.typography.labelMedium) },
                                    selected = selectedTaste == option,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AccentOrange,
                                        selectedLabelColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                    
                    // Cooking Method
                    PreferenceSection(
                        title = "烹饪方式",
                        icon = Icons.Default.Whatshot
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(cookingMethodOptions) { option ->
                                FilterChip(
                                    onClick = { onCookingMethodSelected(option) },
                                    label = { Text(option, style = MaterialTheme.typography.labelMedium) },
                                    selected = selectedCookingMethod == option,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Primary,
                                        selectedLabelColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                    
                    // Appliances
                    PreferenceSection(
                        title = "我有这些厨具",
                        icon = Icons.Default.Microwave
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(applianceOptions) { option ->
                                FilterChip(
                                    onClick = { onApplianceSelected(option) },
                                    label = { Text(option, style = MaterialTheme.typography.labelMedium) },
                                    selected = hasAppliance == option,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Primary,
                                        selectedLabelColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = TextSecondary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
        }
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientSelectionCard(
    ingredient: FoodItem,
    isSelected: Boolean,
    onSelectionChanged: (Boolean) -> Unit
) {
    Card(
        onClick = { onSelectionChanged(!isSelected) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) BorderStroke(2.dp, Primary) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Checkbox
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(
                        color = if (isSelected) Primary else Color.Transparent,
                        shape = CircleShape
                    )
                    .border(
                        width = 2.dp,
                        color = if (isSelected) Primary else TextSecondary.copy(alpha = 0.5f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Food icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = getCategoryColor(ingredient.category).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getCategoryIcon(ingredient.category),
                    contentDescription = null,
                    tint = getCategoryColor(ingredient.category),
                    modifier = Modifier.size(24.dp)
                )
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ingredient.quantity,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (ingredient.daysUntilExpiry <= 3) {
                        Text(
                            text = "• ${ingredient.daysUntilExpiry}天后过期",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ingredient.daysUntilExpiry <= 1) StatusRed else StatusOrange
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiRecipeCard(
    recipe: Recipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFavorite by remember { mutableStateOf(recipe.isFavorite) }
    
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                AsyncImage(
                    model = recipe.imageUrl,
                    contentDescription = recipe.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Match badge
                if (recipe.matchPercentage == 100) {
                    Surface(
                        modifier = Modifier
                            .padding(12.dp)
                            .align(Alignment.TopStart),
                        shape = RoundedCornerShape(8.dp),
                        color = Primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = Color.Black
                            )
                            Text(
                                text = "食材已齐全",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .padding(12.dp)
                            .align(Alignment.TopStart),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${recipe.matchPercentage}% 匹配",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                
                // Favorite button
                IconButton(
                    onClick = { isFavorite = !isFavorite },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.3f),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "收藏",
                        tint = if (isFavorite) StatusRed else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            // Content
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                
                if (recipe.description.isNotEmpty()) {
                    Text(
                        text = recipe.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatChip(
                        icon = Icons.Default.Schedule,
                        text = "${recipe.cookingTime}分钟",
                        tint = TextSecondary
                    )
                    StatChip(
                        icon = Icons.Default.Bolt,
                        text = "${recipe.calories}千卡",
                        tint = TextSecondary
                    )
                    StatChip(
                        icon = Icons.Default.Inventory2,
                        text = "${recipe.matchPercentage}%",
                        tint = Primary
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Cook button
                Button(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary.copy(alpha = 0.1f),
                        contentColor = Primary
                    )
                ) {
                    Text(
                        text = "查看详情",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = tint
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}


private fun getCategoryIcon(category: FoodCategory) = when (category) {
    FoodCategory.VEGETABLE -> Icons.Default.Spa
    FoodCategory.FRUIT -> Icons.Default.Restaurant
    FoodCategory.MEAT_EGG -> Icons.Default.KebabDining
    FoodCategory.SEAFOOD -> Icons.Default.SetMeal
    FoodCategory.PROTEIN -> Icons.Default.EggAlt
    FoodCategory.DAIRY -> Icons.Default.LocalDrink
    FoodCategory.GRAIN -> Icons.Default.Grain
    FoodCategory.CONDIMENT -> Icons.Default.LocalDining
    FoodCategory.DESSERT -> Icons.Default.Cake
    FoodCategory.BEVERAGE -> Icons.Default.LocalCafe
    FoodCategory.SEASONING -> Icons.Default.Restaurant
    FoodCategory.OTHER -> Icons.Default.Category
}

private fun getCategoryColor(category: FoodCategory) = when (category) {
    FoodCategory.VEGETABLE -> StatusGreen
    FoodCategory.FRUIT -> StatusOrange
    FoodCategory.MEAT_EGG -> StatusRed
    FoodCategory.SEAFOOD -> Color(0xFF4FC3F7)
    FoodCategory.PROTEIN -> StatusRed
    FoodCategory.DAIRY -> Color(0xFF64B5F6)
    FoodCategory.GRAIN -> Color(0xFFD4A373)
    FoodCategory.CONDIMENT -> Color(0xFFBA68C8)
    FoodCategory.DESSERT -> Color(0xFFF06292)
    FoodCategory.BEVERAGE -> Color(0xFFFFB74D)
    FoodCategory.SEASONING -> Color(0xFFBA68C8)
    FoodCategory.OTHER -> TextSecondary
}

@Preview(showBackground = true)
@Composable
fun RecipeMatchingScreenPreview() {
    NutriFlowTheme {
        RecipeMatchingScreen(
            onNavigateBack = {},
            onNavigateToRecipeDetail = {}
        )
    }
}
