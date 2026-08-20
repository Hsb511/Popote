package com.team23.domain.grocery.repository

import com.team23.domain.grocery.model.GroceryDomainModel
import kotlinx.coroutines.flow.Flow

interface GroceryListRepository {
    suspend fun toggleInGroceryList(recipeId: String): Boolean
    suspend fun updateServings(recipeId: String, servingsAmount: Int)
    fun getGroceryListRecipes(): Flow<List<GroceryDomainModel.Recipe>>
    fun getGroceryListRecipeIds(): Flow<List<String>>
    suspend fun clearAllGroceryList()
    fun getExcludedIngredientIds(): Flow<Set<String>>
    suspend fun toggleExcludedIngredient(ingredientId: String): Boolean
    fun isInGroceryList(recipeId: String): Flow<Boolean>
}
