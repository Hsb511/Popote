package com.team23.neuracrsrecipes.model.event

sealed interface FavoriteUiEvent {
    data class OpenRecipeDetail(val recipeId: String): FavoriteUiEvent
    data object OpenRemoveAllDialog: FavoriteUiEvent
}
