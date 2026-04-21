package com.example.nutriflow.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nutriflow.data.model.FoodItem
import com.example.nutriflow.data.repository.BmobRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * 食材库存ViewModel
 */
class PantryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BmobRepository()

    private val _uiState = MutableStateFlow(PantryUiState())
    val uiState: StateFlow<PantryUiState> = _uiState.asStateFlow()

    private val _allFoodItems = MutableStateFlow<List<FoodItem>>(emptyList())

    // 当前用户ID（实际应从SessionManager获取）
    private var currentUserId: String = ""

    init {
        // 初始化时加载示例数据
        loadSampleData()
    }

    fun setUserId(userId: String) {
        currentUserId = userId
        loadFoodItems()
    }

    /**
     * 加载用户的食材列表
     */
    fun loadFoodItems() {
        if (currentUserId.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            repository.getFoodItems(currentUserId)
                .onSuccess { items ->
                    _allFoodItems.value = items
                    applyFilters()
                    _uiState.update { it.copy(isLoading = false, error = null) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message)
                    }
                }
        }
    }

    /**
     * 加载示例数据（开发用）
     */
    private fun loadSampleData() {
        val sampleItems = listOf(
            FoodItem(
                objectId = "1",
                name = "有机西兰花",
                quantity = "500g",
                category = com.example.nutriflow.data.model.FoodCategory.VEGETABLE,
                daysUntilExpiry = 2,
                imageUrl = "https://images.unsplash.com/photo-1459411552884-841db9b3cc2a?w=400"
            ),
            FoodItem(
                objectId = "2",
                name = "鲜鸡蛋",
                quantity = "12 枚",
                category = com.example.nutriflow.data.model.FoodCategory.DAIRY,
                daysUntilExpiry = 6,
                imageUrl = "https://images.unsplash.com/photo-1582722872445-44dc5f7e3c8f?w=400"
            ),
            FoodItem(
                objectId = "3",
                name = "大西洋三文鱼",
                quantity = "300g",
                category = com.example.nutriflow.data.model.FoodCategory.SEAFOOD,
                daysUntilExpiry = 4,
                imageUrl = "https://images.unsplash.com/photo-1574781330855-d0db8cc6a79c?w=400"
            ),
            FoodItem(
                objectId = "4",
                name = "鸡胸肉",
                quantity = "400g",
                category = com.example.nutriflow.data.model.FoodCategory.MEAT_EGG,
                daysUntilExpiry = 0,
                imageUrl = "https://images.unsplash.com/photo-1604908176997-125f25cc6f3d?w=400"
            ),
            FoodItem(
                objectId = "5",
                name = "鲜牛奶",
                quantity = "1L",
                category = com.example.nutriflow.data.model.FoodCategory.DAIRY,
                daysUntilExpiry = 1,
                imageUrl = "https://images.unsplash.com/photo-1550583724-b2692b85b150?w=400"
            )
        )
        _allFoodItems.value = sampleItems
        applyFilters()
    }

    /**
     * 设置搜索关键词
     */
    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilters()
    }

    /**
     * 设置分类筛选
     */
    fun setSelectedCategory(category: com.example.nutriflow.data.model.FoodCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
        applyFilters()
    }

    /**
     * 应用筛选
     */
    private fun applyFilters() {
        val state = _uiState.value
        val filtered = _allFoodItems.value.filter { item ->
            val matchesSearch = state.searchQuery.isEmpty() ||
                    item.name.contains(state.searchQuery, ignoreCase = true)
            val matchesCategory = state.selectedCategory == null ||
                    item.category == state.selectedCategory

            matchesSearch && matchesCategory
        }

        _uiState.update { it.copy(foodItems = filtered) }
    }

    /**
     * 添加食材
     */
    fun addFoodItem(item: FoodItem) {
        if (currentUserId.isEmpty()) {
            // 开发模式：直接添加到本地列表
            _allFoodItems.value = _allFoodItems.value + item.copy(objectId = System.currentTimeMillis().toString())
            applyFilters()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            repository.addFoodItem(item, currentUserId)
                .onSuccess {
                    loadFoodItems() // 重新加载列表
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    /**
     * 更新食材
     */
    fun updateFoodItem(item: FoodItem) {
        if (currentUserId.isEmpty()) {
            // 开发模式：直接更新本地列表
            _allFoodItems.value = _allFoodItems.value.map {
                if (it.objectId == item.objectId) item else it
            }
            applyFilters()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            repository.updateFoodItem(item)
                .onSuccess {
                    loadFoodItems() // 重新加载列表
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, error = error.message) }
                }
        }
    }

    /**
     * 删除食材
     */
    fun deleteFoodItem(objectId: String) {
        if (currentUserId.isEmpty()) {
            // 开发模式
            _allFoodItems.value = _allFoodItems.value.filter { it.objectId != objectId }
            applyFilters()
            return
        }

        viewModelScope.launch {
            repository.deleteFoodItem(objectId)
                .onSuccess {
                    _allFoodItems.value = _allFoodItems.value.filter { it.objectId != objectId }
                    applyFilters()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
        }
    }

    /**
     * 获取即将过期的食材
     */
    fun getExpiringItems(): List<FoodItem> {
        return _allFoodItems.value
            .filter { it.daysUntilExpiry <= 3 }
            .sortedBy { it.daysUntilExpiry }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

data class PantryUiState(
    val foodItems: List<FoodItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val selectedCategory: com.example.nutriflow.data.model.FoodCategory? = null
)
