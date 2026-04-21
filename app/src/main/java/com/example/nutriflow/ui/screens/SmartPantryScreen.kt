package com.example.nutriflow.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nutriflow.data.model.*
import com.example.nutriflow.ui.components.*
import com.example.nutriflow.ui.theme.*
import com.example.nutriflow.ui.viewmodel.PantryViewModel
import kotlin.collections.contains
import kotlin.collections.remove

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPantryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToScan: () -> Unit,
    onNavigateToRecipeMatching: () -> Unit,
    onNavigateToShoppingList: () -> Unit = {},
    viewModel: PantryViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FoodCategory?>(null) }

    // Batch delete mode
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedItems = remember { mutableStateOf(setOf<String>()) }

    // Delete confirmation dialog state
    var showBatchDeleteDialog by remember { mutableStateOf(false) }

    val categories = listOf<Pair<FoodCategory?, String>>(
        null to "全部",
        FoodCategory.VEGETABLE to "蔬菜",
        FoodCategory.MEAT_EGG to "肉蛋",
        FoodCategory.SEAFOOD to "海鲜",
        FoodCategory.DAIRY to "乳制品",
        FoodCategory.DESSERT to "甜品",
        FoodCategory.BEVERAGE to "饮品",
        FoodCategory.SEASONING to "调味料"
    )

    // Edit dialog state
    var showEditDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<FoodItem?>(null) }
    var editName by remember { mutableStateOf("") }
    var editQuantity by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf<FoodCategory>(FoodCategory.VEGETABLE) }

    // Delete confirmation dialog state
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletingItem by remember { mutableStateOf<FoodItem?>(null) }

    val filteredItems = uiState.foodItems.filter { item ->
        (selectedCategory == null || item.category == selectedCategory) &&
        (searchQuery.isEmpty() || item.name.contains(searchQuery, ignoreCase = true))
    }

    // Toggle selection mode
    fun toggleSelectionMode() {
        isSelectionMode = !isSelectionMode
        if (!isSelectionMode) {
            selectedItems.value = emptySet()
        }
    }

    // Toggle item selection
    fun toggleItemSelection(objectId: String) {
        val currentSet = selectedItems.value
        if (objectId in currentSet) {
            selectedItems.value = currentSet - objectId
        } else {
            selectedItems.value = currentSet + objectId
        }
    }

    // Select all
    fun selectAll() {
        selectedItems.value = filteredItems.map { it.objectId }.toSet()
    }

    // Batch delete
    fun batchDelete() {
        selectedItems.value.forEach { objectId ->
            viewModel.deleteFoodItem(objectId)
        }
        selectedItems.value = emptySet()
        isSelectionMode = false
        showBatchDeleteDialog = false
    }

    // Edit dialog
    if (showEditDialog && editingItem != null) {
        AlertDialog(
            onDismissRequest = { 
                showEditDialog = false
                editingItem = null
            },
            title = { Text("编辑食材") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editQuantity,
                        onValueChange = { editQuantity = it },
                        label = { Text("数量") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    
                    // Category dropdown
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it }
                    ) {
                        OutlinedTextField(
                            value = editCategory.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("类别") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            FoodCategory.entries.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.displayName) },
                                    onClick = {
                                        editCategory = category
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        editingItem?.let { item ->
                            // 调用ViewModel更新食材
                            val updatedItem = item.copy(
                                name = editName,
                                quantity = editQuantity,
                                category = editCategory
                            )
                            viewModel.updateFoodItem(updatedItem)
                            showEditDialog = false
                            editingItem = null
                        }
                    }
                ) {
                    Text("保存", color = Primary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showEditDialog = false
                        editingItem = null
                    }
                ) {
                    Text("取消")
                }
            }
        )
    }

    // Delete confirmation dialog
    if (showDeleteDialog && deletingItem != null) {
        AlertDialog(
            onDismissRequest = { 
                showDeleteDialog = false
                deletingItem = null
            },
            title = { Text("删除食材") },
            text = { Text("确定要删除「${deletingItem?.name}」吗？此操作无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingItem?.let { item ->
                            viewModel.deleteFoodItem(item.objectId)
                        }
                        showDeleteDialog = false
                        deletingItem = null
                    }
                ) {
                    Text("删除", color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showDeleteDialog = false
                        deletingItem = null
                    }
                ) {
                    Text("取消")
                }
            }
        )
    }

    // Batch delete confirmation dialog
    if (showBatchDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteDialog = false },
            title = { Text("批量删除") },
            text = { Text("确定要删除选中的 ${selectedItems.value.size} 个食材吗？此操作无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = { batchDelete() }
                ) {
                    Text("删除", color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBatchDeleteDialog = false }
                ) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            PantryTopBar(
                onNavigateBack = onNavigateBack,
                isSelectionMode = isSelectionMode,
                selectedCount = selectedItems.value.size,
                totalCount = filteredItems.size,
                onSelectAll = ::selectAll,
                onExitSelectionMode = ::toggleSelectionMode,
                onBatchDelete = { showBatchDeleteDialog = true }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("搜索食材...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "清除")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category tabs
            ScrollableTabRow(
                selectedTabIndex = categories.indexOfFirst { it.first == selectedCategory },
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = Primary,
                edgePadding = 16.dp,
                divider = { Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) }
            ) {
                categories.forEach { (category, label) ->
                    Tab(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        text = {
                            Text(
                                text = label,
                                fontWeight = if (selectedCategory == category) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        selectedContentColor = Primary,
                        unselectedContentColor = TextSecondary
                    )
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Scan entry card
                    item {
                        Card(
                            onClick = onNavigateToScan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Primary.copy(alpha = 0.05f)
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 2.dp,
                                color = TextSecondary.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                FloatingActionButton(
                                    onClick = onNavigateToScan,
                                    containerColor = Primary,
                                    contentColor = BackgroundDark,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "拍照录入",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "扫描食材自动入库",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    // Section header with batch delete button
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "智能库存清单",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${filteredItems.size} 件食材",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Primary
                                )
                            }

                            // Batch delete toggle button
                            if (filteredItems.isNotEmpty()) {
                                TextButton(
                                    onClick = ::toggleSelectionMode
                                ) {
                                    Text(
                                        text = if (isSelectionMode) "取消" else "管理",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Primary
                                    )
                                }
                            }
                        }
                    }

                    // Food items with edit/delete
                    items(filteredItems) { item ->
                        val isSelected = item.objectId in selectedItems.value
                        FoodItemCard(
                            foodItem = item,
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            onClick = {
                                if (isSelectionMode) {
                                    toggleItemSelection(item.objectId)
                                } /* else { TODO: Show detail } */
                            },
                            onEdit = {
                                if (!isSelectionMode) {
                                    editingItem = item
                                    editName = item.name
                                    editQuantity = item.quantity
                                    editCategory = item.category
                                    showEditDialog = true
                                }
                            },
                            onDelete = {
                                if (!isSelectionMode) {
                                    deletingItem = item
                                    showDeleteDialog = true
                                }
                            },
                            onQuantityChange = { newQuantity ->
                                if (!isSelectionMode) {
                                    viewModel.updateFoodItem(item.copy(quantity = newQuantity))
                                }
                            }
                        )
                    }

                    // Bottom padding for FAB
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantryTopBar(
    onNavigateBack: () -> Unit,
    isSelectionMode: Boolean = false,
    selectedCount: Int = 0,
    totalCount: Int = 0,
    onSelectAll: () -> Unit = {},
    onExitSelectionMode: () -> Unit = {},
    onBatchDelete: () -> Unit = {}
) {
    TopAppBar(
        title = {
            if (isSelectionMode) {
                Text("已选 $selectedCount / $totalCount")
            } else {
                Column {
                    Text(
                        text = "膳流 · 智控",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "智能家庭食物零浪费系统",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = if (isSelectionMode) onExitSelectionMode else onNavigateBack) {
                Icon(
                    imageVector = if (isSelectionMode) Icons.Default.Close else Icons.Default.Eco,
                    contentDescription = null,
                    tint = if (isSelectionMode) TextSecondary else Primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        actions = {
            if (isSelectionMode) {
                // Select all button
                TextButton(onClick = onSelectAll) {
                    Text(
                        text = if (selectedCount == totalCount) "全不选" else "全选",
                        color = Primary
                    )
                }
                // Batch delete button
                if (selectedCount > 0) {
                    IconButton(onClick = onBatchDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "批量删除",
                            tint = StatusRed
                        )
                    }
                }
            } else {
                IconButton(onClick = { /* TODO: Settings */ }) {
                    Icon(Icons.Outlined.Settings, contentDescription = "设置")
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Preview(showBackground = true)
@Composable
fun SmartPantryScreenPreview() {
    NutriFlowTheme {
        SmartPantryScreen(
            onNavigateBack = {},
            onNavigateToScan = {},
            onNavigateToRecipeMatching = {}
        )
    }
}
