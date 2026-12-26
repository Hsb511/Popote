package com.team23.neuracrsrecipes.model.action

sealed interface FavoriteAction {
    data class RecipeClick(val recipeId: String): FavoriteAction
    data class FavoriteClick(val recipeId: String): FavoriteAction
    data object DisplayClick: FavoriteAction
    data object LocalPhoneClick: FavoriteAction
    data object TranslationClick: FavoriteAction
    data class ToggleGroceryListClick(val recipeId: String): FavoriteAction
    data object OpenRemoveAll: FavoriteAction
    data object RemoveAllConfirm: FavoriteAction
}
