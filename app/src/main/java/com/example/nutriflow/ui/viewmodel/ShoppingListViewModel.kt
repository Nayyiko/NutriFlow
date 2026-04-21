package com.example.nutriflow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nutriflow.data.model.ShoppingItem
import com.example.nutriflow.data.repository.BmobRepository
import com.example.nutriflow.network.AppUser
import cn.bmob.v3.BmobUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ShoppingListViewModel : ViewModel() {

    private val _items = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val items: StateFlow<List<ShoppingItem>> = _items.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val bmobRepository = BmobRepository()

    fun loadItems(userId: String?) {
        val currentUserId = userId ?: BmobUser.getCurrentUser(AppUser::class.java)?.objectId
        if (currentUserId == null) return

        viewModelScope.launch {
            _isLoading.value = true
            bmobRepository.getShoppingItems(currentUserId)
                .onSuccess {
                    _items.value = it
                }
                .onFailure {
                    // Handle error
                }
            _isLoading.value = false
        }
    }

    fun addItem(name: String, quantity: String = "1", userId: String? = null, isAiSuggestion: Boolean = false) {
        val currentUserId = userId ?: BmobUser.getCurrentUser(AppUser::class.java)?.objectId ?: return

        val newItem = ShoppingItem(
            name = name,
            quantity = quantity,
            category = "其他", // Default category
            isChecked = false,
            userId = currentUserId,
            isAiSuggestion = isAiSuggestion,
            suggestionReason = if (isAiSuggestion) "AI智能助手推荐" else ""
        )

        viewModelScope.launch {
            // Optimistic update
            _items.value = _items.value + newItem

            bmobRepository.addShoppingItem(newItem, currentUserId)
                .onSuccess { objectId ->
                    // Update with real ID if needed, or reload
                    loadItems(currentUserId)
                }
                .onFailure {
                    // Revert optimistic update ideally, or just show error
                    loadItems(currentUserId)
                }
        }
    }

    fun toggleCheck(item: ShoppingItem) {
        val updates = mapOf("isChecked" to !item.isChecked)
        viewModelScope.launch {
            // Optimistic update
            _items.value = _items.value.map {
                if (it.objectId == item.objectId) it.copy(isChecked = !item.isChecked) else it
            }

            bmobRepository.updateShoppingItem(item.objectId, updates)
                .onFailure {
                    // Revert on error
                    // For simplicity, just reload
                    val currentUserId = BmobUser.getCurrentUser(AppUser::class.java)?.objectId
                    if (currentUserId != null) loadItems(currentUserId)
                }
        }
    }

    fun deleteItem(item: ShoppingItem) {
        viewModelScope.launch {
            // Optimistic update
            _items.value = _items.value.filter { it.objectId != item.objectId }

            bmobRepository.deleteShoppingItem(item.objectId)
                .onFailure {
                    val currentUserId = BmobUser.getCurrentUser(AppUser::class.java)?.objectId
                    if (currentUserId != null) loadItems(currentUserId)
                }
        }
    }

    fun clearCompletedItems() {
        viewModelScope.launch {
            val completedItems = _items.value.filter { it.isChecked }
            if (completedItems.isEmpty()) return@launch

            // Optimistic update
            _items.value = _items.value.filter { !it.isChecked }

            // Delete each item from backend
            completedItems.forEach { item ->
                bmobRepository.deleteShoppingItem(item.objectId)
                    // We could collect errors, but for now assuming individual failures will just be inconsistencies until next reload
            }
        }
    }

    fun acceptAiSuggestion(item: ShoppingItem) {
        if (item.objectId.isBlank()) return
        val updates = mapOf(
            "isAiSuggestion" to false,
            "suggestionReason" to ""
        )
        viewModelScope.launch {
            // Optimistic update
            _items.value = _items.value.map {
                if (it.objectId == item.objectId) it.copy(isAiSuggestion = false, suggestionReason = "") else it
            }

            bmobRepository.updateShoppingItem(item.objectId, updates)
                .onFailure {
                    val currentUserId = BmobUser.getCurrentUser(AppUser::class.java)?.objectId
                    if (currentUserId != null) loadItems(currentUserId)
                }
        }
    }
}
