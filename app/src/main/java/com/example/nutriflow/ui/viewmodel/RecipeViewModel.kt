package com.example.nutriflow.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nutriflow.data.model.CookingHistory
import com.example.nutriflow.data.model.FavoriteRecipe
import com.example.nutriflow.data.model.Recipe
import com.example.nutriflow.data.repository.BmobRepository
import com.example.nutriflow.data.repository.RecipeRepository
import com.example.nutriflow.data.local.TemporaryRecipeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date

class RecipeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<RecipeUiState>(RecipeUiState.Idle)
    val uiState: StateFlow<RecipeUiState> = _uiState.asStateFlow()

    private val repository = RecipeRepository
    private val bmobRepository = BmobRepository()

    fun loadRecipe(recipeId: String, userId: String? = null) {
        if (recipeId.isEmpty()) {
            _uiState.value = RecipeUiState.Error("无效的食谱ID")
            return
        }

        // 1. Check Temporary Cache First (For AI Generated Recipes)
        if (TemporaryRecipeManager.contains(recipeId)) {
            val tempRecipe = TemporaryRecipeManager.get(recipeId)
            if (tempRecipe != null) {
                _uiState.value = RecipeUiState.Success(tempRecipe)
                return // Skip Bmob call
            }
        }

        viewModelScope.launch {
            _uiState.value = RecipeUiState.Loading
            
            repository.getRecipe(recipeId)
                .onSuccess { recipe ->
                    var finalRecipe = recipe
                    // If userId is provided, check if it's favorited
                    if (userId != null) {
                        bmobRepository.isRecipeFavorited(recipeId, userId).onSuccess { isFav ->
                            finalRecipe = recipe.copy(isFavorite = isFav)
                        }
                    }
                    _uiState.value = RecipeUiState.Success(finalRecipe)
                }
                .onFailure { error ->
                    _uiState.value = RecipeUiState.Error(error.message ?: "加载失败")
                }
        }
    }

    fun publishRecipe(recipe: Recipe, userId: String, imagePath: String? = null) {
        if (userId.isBlank()) {
            _uiState.value = RecipeUiState.Error("用户未登录")
            return
        }

        viewModelScope.launch {

            _uiState.value = RecipeUiState.Loading
            
            var finalImageUrl = recipe.imageUrl
            
            // 如果提供了本地图片路径，先上传图片
            if (!imagePath.isNullOrEmpty()) {
                bmobRepository.uploadAvatar(imagePath).onSuccess { url ->
                    finalImageUrl = url
                }.onFailure {
                    // 图片上传失败时继续保存，使用原来的 imageUrl
                }
            }
            
            val recipeToSave = recipe.copy(imageUrl = finalImageUrl)
            
            bmobRepository.addRecipe(recipeToSave, userId)
                .onSuccess { objectId ->
                    val finalRecipe = recipeToSave.copy(objectId = objectId)
                    RecipeRepository.registerRecipe(finalRecipe)
                    
                    // 自创食谱已通过 isOwnRecipe=true 标记，无需重复收藏
                    _uiState.value = RecipeUiState.PublishSuccess
                }
                .onFailure { error ->
                    _uiState.value = RecipeUiState.Error(error.message ?: "发布失败")
                }
        }
    }

    fun toggleFavorite(userId: String) {
        val currentState = _uiState.value
        if (currentState is RecipeUiState.Success) {
            val recipe = currentState.recipe
            viewModelScope.launch {
                if (recipe.isFavorite) {
                    bmobRepository.removeFavoriteRecipe(recipe.objectId, userId)
                        .onSuccess {
                            _uiState.value = RecipeUiState.Success(recipe.copy(isFavorite = false))
                        }
                } else {
                    val favoriteRecipe = FavoriteRecipe(
                        recipeId = recipe.objectId,
                        recipeName = recipe.name,
                        recipeImageUrl = recipe.imageUrl,
                        recipeDescription = recipe.description,
                        cookingTime = recipe.cookingTime,
                        calories = recipe.calories,
                        favoritedAt = Date(),
                        userId = userId
                    )
                    bmobRepository.addFavoriteRecipe(favoriteRecipe, userId)
                        .onSuccess {
                            _uiState.value = RecipeUiState.Success(recipe.copy(isFavorite = true))
                        }
                }
            }
        }
    }

    fun addToHistory(recipe: Recipe, userId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            val history = CookingHistory(
                recipeId = recipe.objectId,
                recipeName = recipe.name,
                recipeImageUrl = recipe.imageUrl,
                cookingTime = recipe.cookingTime,
                cookedAt = Date(),
                userId = userId
            )
            bmobRepository.addCookingHistory(history, userId)
        }
    }

    fun resetState() {
        _uiState.value = RecipeUiState.Idle
    }

    sealed class RecipeUiState {
        object Idle : RecipeUiState()
        object Loading : RecipeUiState()
        data class Success(val recipe: Recipe) : RecipeUiState()
        object PublishSuccess : RecipeUiState()
        data class Error(val message: String) : RecipeUiState()
    }
}
