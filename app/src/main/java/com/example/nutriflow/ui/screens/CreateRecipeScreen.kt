package com.example.nutriflow.ui.screens

import android.net.Uri
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.nutriflow.data.model.*
import com.example.nutriflow.ui.theme.*
import com.example.nutriflow.ui.viewmodel.PantryViewModel
import com.example.nutriflow.ui.viewmodel.RecipeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRecipeScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    pantryViewModel: PantryViewModel = viewModel(),
    recipeViewModel: RecipeViewModel = viewModel()
) {
    val context = LocalContext.current
    var coverImageUri by remember { mutableStateOf<Uri?>(null) }
    var coverImagePath by remember { mutableStateOf<String?>(null) }
    var recipeName by remember { mutableStateOf("") }
    var cookingTime by remember { mutableStateOf("30 分钟") }
    var difficulty by remember { mutableStateOf(Difficulty.MEDIUM) }
    
    val ingredients = remember { mutableStateListOf<RecipeIngredient>(RecipeIngredient()) }
    val steps = remember { mutableStateListOf<CookingStep>(CookingStep(stepNumber = 1)) }
    
    // Pantry selection dialog
    var showPantryDialog by remember { mutableStateOf(false) }
    val pantryState by pantryViewModel.uiState.collectAsState()
    val recipeState by recipeViewModel.uiState.collectAsState()

    LaunchedEffect(recipeState) {
        if (recipeState is RecipeViewModel.RecipeUiState.PublishSuccess) {
            Toast.makeText(context, "食谱发布成功！", Toast.LENGTH_SHORT).show()
            recipeViewModel.resetState()
            onNavigateBack()
        } else if (recipeState is RecipeViewModel.RecipeUiState.Error) {
            Toast.makeText(context, (recipeState as RecipeViewModel.RecipeUiState.Error).message, Toast.LENGTH_SHORT).show()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        coverImageUri = uri
        // 将URI转换为可上传的文件路径
        uri?.let {
            coverImagePath = getFilePathFromUri(context, it)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("创建自定义食谱", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text("取消", color = TextSecondary)
                    }
                },
                actions = {
                    if (recipeState is RecipeViewModel.RecipeUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp).padding(end = 16.dp),
                            strokeWidth = 2.dp,
                            color = Primary
                        )
                    } else {
                        Button(
                            onClick = {
                                if (recipeName.isBlank()) {
                                    Toast.makeText(context, "请输入食谱名称", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (ingredients.all { it.name.isBlank() }) {
                                    Toast.makeText(context, "请至少添加一个食材", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                val newRecipe = Recipe(
                                    name = recipeName,
                                    imageUrl = "", // Will be set after upload
                                    description = "用户创建的自定义食谱",
                                    cookingTime = cookingTime.replace(" 分钟", "").replace("+", "").toIntOrNull() ?: 30,
                                    difficulty = difficulty,
                                    ingredients = ingredients.filter { it.name.isNotBlank() },
                                    steps = steps.filter { it.description.isNotBlank() }
                                )
                                recipeViewModel.publishRecipe(newRecipe, userId, coverImagePath)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp)
                        ) {
                            Text("发布", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Cover Image
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { launcher.launch("image/*") }
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverImageUri != null) {
                        AsyncImage(
                            model = coverImageUri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier.size(56.dp),
                                shadowElevation = 2.dp
                            ) {
                                Icon(
                                    Icons.Rounded.AddAPhoto,
                                    contentDescription = null,
                                    tint = Primary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("添加食谱封面图", fontWeight = FontWeight.Medium, color = TextSecondary)
                            Text("建议尺寸 16:9", fontSize = 12.sp, color = TextSecondary.copy(alpha = 0.7f))
                        }
                    }
                }
            }

            // Recipe Basic Info
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column {
                        SectionLabel("食谱名称")
                        TextField(
                            value = recipeName,
                            onValueChange = { recipeName = it },
                            placeholder = { Text("输入美味的菜名...", color = TextSecondary.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(16.dp),
                            textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            SectionLabel("烹饪时长")
                            var expandedTime by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = expandedTime,
                                onExpandedChange = { expandedTime = it }
                            ) {
                                OutlinedTextField(
                                    value = cookingTime,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { Icon(Icons.Rounded.ExpandMore, null) },
                                    // 修复：移除无效的 menuAnchor 参数
                                    modifier = Modifier,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedBorderColor = Primary.copy(alpha = 0.5f),
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedTime,
                                    onDismissRequest = { expandedTime = false }
                                ) {
                                    listOf("15 分钟", "30 分钟", "45 分钟", "60 分钟+").forEach {
                                        DropdownMenuItem(
                                            text = { Text(it) },
                                            onClick = {
                                                cookingTime = it
                                                expandedTime = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            SectionLabel("难度分级")
                            var expandedDiff by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = expandedDiff,
                                onExpandedChange = { expandedDiff = it }
                            ) {
                                OutlinedTextField(
                                    value = difficulty.displayName,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { Icon(Icons.Rounded.ExpandMore, null) },
                                    // 修复：移除无效的 menuAnchor 参数
                                    modifier = Modifier,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedBorderColor = Primary.copy(alpha = 0.5f),
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedDiff,
                                    onDismissRequest = { expandedDiff = false }
                                ) {
                                    Difficulty.entries.forEach {
                                        DropdownMenuItem(
                                            text = { Text(it.displayName) },
                                            onClick = {
                                                difficulty = it
                                                expandedDiff = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Ingredients
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("食材清单")
                    Button(
                        onClick = { showPantryDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary.copy(alpha = 0.1f),
                            contentColor = Primary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Rounded.Inventory2, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("从库存关联", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            itemsIndexed(ingredients) { index, ingredient ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = ingredient.name,
                        onValueChange = { ingredients[index] = ingredient.copy(name = it) },
                        placeholder = { Text("食材名称", fontSize = 14.sp) },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    TextField(
                        value = ingredient.quantity,
                        onValueChange = { ingredients[index] = ingredient.copy(quantity = it) },
                        placeholder = { Text("用量", fontSize = 14.sp) },
                        modifier = Modifier.width(100.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    IconButton(
                        onClick = { ingredients.removeAt(index) },
                        enabled = ingredients.size > 1
                    ) {
                        Icon(
                            Icons.Rounded.RemoveCircleOutline,
                            contentDescription = null,
                            tint = if (ingredients.size > 1) TextSecondary else TextSecondary.copy(alpha = 0.3f)
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { ingredients.add(RecipeIngredient()) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("添加食材", fontWeight = FontWeight.Medium)
                }
            }

            // Steps
            item {
                SectionLabel("步骤描述")
            }

            itemsIndexed(steps) { index, step ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Primary.copy(alpha = 0.1f),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "${index + 1}",
                                        color = Primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            TextField(
                                value = step.description,
                                onValueChange = { steps[index] = step.copy(description = it) },
                                placeholder = { Text("描述烹饪的这一步...", fontSize = 14.sp) },
                                modifier = Modifier.weight(1f),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                minLines = 2
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Step image placeholder
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { /* TODO: Step image picker */ },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, null, tint = TextSecondary.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { steps.add(CookingStep(stepNumber = steps.size + 1)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary.copy(alpha = 0.05f),
                        contentColor = Primary
                    )
                ) {
                    Icon(Icons.Rounded.AddCircle, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("添加步骤", fontWeight = FontWeight.Bold)
                }
            }

            // Tips Section
            item {
                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, tint = Primary)
                        Text(
                            text = "小贴士：详细的步骤描述和清晰的照片有助于其他用户更好地复刻您的美味。关联库存食材可帮助 NutriFlow 更准确地追踪您的食材有效期。",
                            fontSize = 12.sp,
                            color = Color(0xFF2E7D32),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Pantry Selection Dialog
    if (showPantryDialog) {
        AlertDialog(
            onDismissRequest = { showPantryDialog = false },
            title = { Text("关联库存食材") },
            text = {
                Box(modifier = Modifier.heightIn(max = 400.dp)) {
                    if (pantryState.foodItems.isEmpty()) {
                        Text("库存中没有食材", modifier = Modifier.padding(16.dp))
                    } else {
                        LazyColumn {
                            items(items = pantryState.foodItems) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            // Add to ingredients list
                                            ingredients.add(RecipeIngredient(name = item.name, quantity = item.quantity, isInStock = true))
                                            // Optional: remove initial empty ingredient if it's the only one
                                            if (ingredients.size > 1 && ingredients[0].name.isEmpty()) {
                                                ingredients.removeAt(0)
                                            }
                                            showPantryDialog = false
                                        }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = item.imageUrl,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(item.name, fontWeight = FontWeight.Bold)
                                        Text("剩余: ${item.quantity}", fontSize = 12.sp, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPantryDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

/**
 * 辅助函数：将 Uri 转换为本地文件路径
 */
private fun getFilePathFromUri(context: android.content.Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val file = File(context.cacheDir, "recipe_cover_${System.currentTimeMillis()}.jpg")
        val outputStream = FileOutputStream(file)
        inputStream?.copyTo(outputStream)
        inputStream?.close()
        outputStream.close()
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
