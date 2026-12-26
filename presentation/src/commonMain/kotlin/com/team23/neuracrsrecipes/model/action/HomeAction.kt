package com.team23.neuracrsrecipes.model.action

sealed interface HomeAction {

    data object RefreshRecipes: HomeAction
    data class ToggleFavorite(val recipeId: String, val recipeTitle: String): HomeAction
    data object ShowLocalPhoneMessage: HomeAction
    data object ShowTranslationMessage: HomeAction
    data class ToggleGroceryList(val recipeId: String, val recipeTitle: String): HomeAction
}
