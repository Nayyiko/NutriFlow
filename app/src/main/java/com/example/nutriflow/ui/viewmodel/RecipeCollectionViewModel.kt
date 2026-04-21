package com.example.nutriflow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nutriflow.data.model.Recipe
import com.example.nutriflow.data.model.FavoriteRecipe
import com.example.nutriflow.data.repository.BmobRepository
import com.example.nutriflow.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RecipeCollectionViewModel : ViewModel() {
    private val bmobRepository = BmobRepository()
    private val recipeRepository = RecipeRepository

    private val _uiState = MutableStateFlow<CollectionUiState>(CollectionUiState.Loading)
    val uiState: StateFlow<CollectionUiState> = _uiState.asStateFlow()

    fun loadFavorites(userId: String) {
        viewModelScope.launch {
            _uiState.value = CollectionUiState.Loading
            bmobRepository.getFavoriteRecipes(userId)
                .onSuccess { favoriteRecipes ->
                    // Convert FavoriteRecipe to Recipe model for the UI
                    val recipes = favoriteRecipes.map { fav ->
                        // For self-created recipes, recipeId is empty, so use objectId
                        val effectiveId = fav.recipeId.ifBlank { fav.objectId }
                        Recipe(
                            objectId = effectiveId,
                            name = fav.recipeName,
                            imageUrl = fav.recipeImageUrl,
                            description = fav.recipeDescription,
                            cookingTime = fav.cookingTime,
                            calories = fav.calories,
                            ingredients = fav.ingredients,
                            steps = fav.steps,
                            isFavorite = true
                        )
                    }.distinctBy { it.objectId } // 确保 objectId 唯一，防止 LazyColumn Key 重复导致闪退

                    _uiState.value = CollectionUiState.Success(recipes)
                }
                .onFailure { error ->
                    _uiState.value = CollectionUiState.Error(error.message ?: "加载收藏失败")
                }
        }
    }

    fun removeFavorite(recipeId: String, userId: String) {
        viewModelScope.launch {
            bmobRepository.removeFavoriteRecipe(recipeId, userId)
                .onSuccess {
                    val currentState = _uiState.value
                    if (currentState is CollectionUiState.Success) {
                        val updatedList = currentState.recipes.filter { it.objectId != recipeId }
                        _uiState.value = CollectionUiState.Success(updatedList)
                    }
                }
        }
    }

    sealed class CollectionUiState {
        object Loading : CollectionUiState()
        data class Success(val recipes: List<Recipe>) : CollectionUiState()
        data class Error(val message: String) : CollectionUiState()
    }
}
