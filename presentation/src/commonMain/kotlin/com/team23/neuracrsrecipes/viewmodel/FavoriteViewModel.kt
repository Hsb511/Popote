package com.team23.neuracrsrecipes.viewmodel

import com.team23.domain.favorite.repository.FavoriteRepository
import com.team23.domain.favorite.usecase.GetAllFavoritesUseCase
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.preference.model.PreferenceDomainModel
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.neuracrsrecipes.extension.next
import com.team23.neuracrsrecipes.handler.SnackbarHandler
import com.team23.neuracrsrecipes.mapper.DisplayTypeUiMapper
import com.team23.neuracrsrecipes.mapper.SummarizedRecipeUiMapper
import com.team23.neuracrsrecipes.model.action.FavoriteAction
import com.team23.neuracrsrecipes.model.event.FavoriteUiEvent
import com.team23.neuracrsrecipes.model.uimodel.SnackbarResultUiModel
import com.team23.neuracrsrecipes.model.uistate.FavoriteUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoriteViewModel(
    getAllFavoritesUseCase: GetAllFavoritesUseCase,
    private val preferenceRepository: PreferenceRepository,
    private val favoriteRepository: FavoriteRepository,
    private val groceryListRepository: GroceryListRepository,
    private val summarizedRecipeUiMapper: SummarizedRecipeUiMapper,
    private val displayTypeUiMapper: DisplayTypeUiMapper,
    private val viewModelScope: CoroutineScope,
    private val snackbarHandler: SnackbarHandler,
) {
    val uiState: StateFlow<FavoriteUiState> = combine(
        getAllFavoritesUseCase.invoke(),
        preferenceRepository.getDisplayType().map(displayTypeUiMapper::toDisplayTypeUiModel),
        preferenceRepository.getTranslationPreferences(),
    ) { favorites, displayType, translationPref ->
        if (favorites.isEmpty()) {
            FavoriteUiState.Data.Empty
        } else {
            FavoriteUiState.Data.WithFavorites(
                displayType = displayType,
                favorites = summarizedRecipeUiMapper.toUiModels(favorites, translationPref),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FavoriteUiState.Loading)

    private val _uiEvent = MutableSharedFlow<FavoriteUiEvent>()
    val uiEvent = _uiEvent

    fun onAction(action: FavoriteAction) {
        when (action) {
            is FavoriteAction.FavoriteClick -> onFavoriteClick(action.recipeId)
            is FavoriteAction.DisplayClick -> onDisplayTypeClick()
            is FavoriteAction.LocalPhoneClick -> onLocalPhoneClick()
            is FavoriteAction.TranslationClick -> onTranslationClick()
            is FavoriteAction.RemoveAllConfirm -> onRemoveAllConfirm()
            is FavoriteAction.ToggleGroceryListClick -> onToggleGroceryListClick(action.recipeId)
            is FavoriteAction.OpenRemoveAll -> emitUiEvent(FavoriteUiEvent.OpenRemoveAllDialog)
            is FavoriteAction.RecipeClick -> emitUiEvent(FavoriteUiEvent.OpenRecipeDetail(action.recipeId))
        }
    }

    fun onFavoriteClick(recipeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            favoriteRepository.updateFavorite(recipeId)
        }
    }

    fun onDisplayTypeClick() {
        val currentState = uiState.value
        if (currentState is FavoriteUiState.Data.WithFavorites) {
            val newDisplayType = currentState.displayType.next()
            viewModelScope.launch(Dispatchers.IO) {
                preferenceRepository.setDisplayType(displayTypeUiMapper.toDisplayTypeDomainModel(newDisplayType))
            }
        }
    }

    fun onLocalPhoneClick() {
        viewModelScope.launch(Dispatchers.IO) {
            snackbarHandler.showLocalPhoneMessage()
        }
    }

    private fun onTranslationClick() {
        viewModelScope.launch(Dispatchers.IO) {
            snackbarHandler.showTranslationMessage()
        }
    }

    fun onRemoveAllConfirm() {
        viewModelScope.launch(Dispatchers.IO) {
            favoriteRepository.clearAllFavorites()
        }
    }

    fun onToggleGroceryListClick(recipeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentState = (uiState.value as? FavoriteUiState.Data) as? FavoriteUiState.Data.WithFavorites
            val recipeTitle = currentState?.favorites?.find { it.id == recipeId }?.title.orEmpty()
            val isInGroceryList = groceryListRepository.toggleInGroceryList(recipeId)
            if (isInGroceryList) {
                val result = snackbarHandler.showGroceryListMessage(recipeTitle)
                if (result == SnackbarResultUiModel.ActionPerformed) {
                    groceryListRepository.toggleInGroceryList(recipeId)
                }
            }
        }
    }

    private fun emitUiEvent(event: FavoriteUiEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiEvent.emit(event)
        }
    }
}
