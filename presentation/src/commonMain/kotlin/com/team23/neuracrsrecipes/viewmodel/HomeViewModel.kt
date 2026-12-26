package com.team23.neuracrsrecipes.viewmodel

import com.team23.domain.favorite.repository.FavoriteRepository
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.preference.model.PreferenceDomainModel
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.repository.RecipeRepository
import com.team23.domain.recipe.usecase.GetAllSummarizedRecipesUseCase
import com.team23.domain.recipe.usecase.GetFullRecipeByIdUseCase
import com.team23.domain.recipe.usecase.GetPromotedLanesUseCase
import com.team23.domain.recipe.usecase.OverwriteAllSummarizedRecipesUseCase
import com.team23.neuracrsrecipes.handler.SnackbarHandler
import com.team23.neuracrsrecipes.mapper.PromotedLaneUiMapper
import com.team23.neuracrsrecipes.mapper.SummarizedRecipeUiMapper
import com.team23.neuracrsrecipes.mapper.TagUiMapper
import com.team23.neuracrsrecipes.model.action.HomeAction
import com.team23.neuracrsrecipes.model.uimodel.ErrorUiModel
import com.team23.neuracrsrecipes.model.uimodel.SnackbarResultUiModel
import com.team23.neuracrsrecipes.model.uimodel.SummarizedRecipeUiModel
import com.team23.neuracrsrecipes.model.uistate.HomeUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.component.getScopeName

class HomeViewModel(
    private val getAllSummarizedRecipesUseCase: GetAllSummarizedRecipesUseCase,
    private val getFullRecipeByIdUseCase: GetFullRecipeByIdUseCase,
    private val getPromotedLanesUseCase: GetPromotedLanesUseCase,
    private val overwriteAllSummarizedRecipesUseCase: OverwriteAllSummarizedRecipesUseCase,
    private val favoriteRepository: FavoriteRepository,
    private val groceryListRepository: GroceryListRepository,
    private val preferenceRepository: PreferenceRepository,
    private val recipeRepository: RecipeRepository,
    private val summarizedRecipeUiMapper: SummarizedRecipeUiMapper,
    private val promotedLaneUiMapper: PromotedLaneUiMapper,
    private val tagUiMapper: TagUiMapper,
    private val viewModelScope: CoroutineScope,
    private val snackbarHandler: SnackbarHandler,
) {
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState

    private var translationPref: PreferenceDomainModel.Translation? = null
    private var loadJob: Job? = null

    fun onVisible() = loadRecipes(refresh = false)

    private fun loadRecipes(refresh: Boolean) {
        if (loadJob?.isActive == true) return
        val current = _uiState.value as? HomeUiState.Data
        if (refresh && current == null) return

        if (current == null) {
            _uiState.value = HomeUiState.Loading
            viewModelScope.launch { snackbarHandler.showStartLoading() }
        } else if (refresh) {
            _uiState.value = current.copy(isRefreshing = true)
        }

        loadJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val preference = preferenceRepository.getTranslationPreferences().firstOrNull()
                if (!refresh && current != null && preference == translationPref && syncStoredRecipes(current)) {
                    return@launch
                }

                val (recipes, newRecipesCount) = getRecipes(refresh, preference)
                if (current == null || refresh) {
                    viewModelScope.launch { snackbarHandler.showLoadingRecipe(newRecipesCount) }
                }
                val data = HomeUiState.Data(
                    recipes = summarizedRecipeUiMapper.toUiModels(recipes, preference),
                    promotedLanes = promotedLaneUiMapper.toPromotedLaneUiModels(getPromotedLanesUseCase.invoke(), preference),
                )
                translationPref = preference
                _uiState.value = data
                viewModelScope.launch(Dispatchers.IO) {
                    loadCuisineFlags(recipes)
                    if (refresh || (current == null && newRecipesCount != 0)) {
                        snackbarHandler.showLoadingEnded()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (current == null) {
                    snackbarHandler.showLoadingRecipe(0)
                    _uiState.value = HomeUiState.Error(
                        errorUiModel = ErrorUiModel(
                            message = "${e.getScopeName()} ${e.message}",
                            redirectToWebsite = {},
                        )
                    )
                } else if (refresh) {
                    _uiState.update { if (it is HomeUiState.Data) it.copy(isRefreshing = false) else it }
                }
            }
        }
    }

    private suspend fun getRecipes(
        refresh: Boolean,
        preference: PreferenceDomainModel.Translation?,
    ): Pair<List<RecipeDomainModel.Summarized>, Int> {
        if (!refresh) return getAllSummarizedRecipesUseCase.invoke().getOrThrow()
        val updated = overwriteAllSummarizedRecipesUseCase.invoke().getOrThrow()
        if (preference !is PreferenceDomainModel.Translation.WithLocale) return updated

        // The overwrite use case returns untranslated summaries.
        return getAllSummarizedRecipesUseCase.invoke().getOrThrow().first to updated.second
    }

    // Detail can change favorites and groceries without invalidating translated titles.
    private suspend fun syncStoredRecipes(current: HomeUiState.Data): Boolean {
        val stored = recipeRepository.getAllSummarizedRecipes().associateBy { it.id }
        if (stored.size != current.recipes.size || current.recipes.any { it.id !in stored }) return false

        updateRecipes { recipe ->
            val summary = stored[recipe.id] ?: return@updateRecipes recipe
            recipe.copy(isFavorite = summary.isFavorite, isInGroceryList = summary.isInGroceryList)
        }
        return true
    }

    private suspend fun loadCuisineFlags(recipes: List<RecipeDomainModel.Summarized>) {
        recipes.forEach { recipe ->
            val fullRecipe = getFullRecipeByIdUseCase.invoke(recipe.id, translate = false)
                .firstOrNull()?.getOrNull() ?: return@forEach
            val flag = tagUiMapper.toFlagProperty(fullRecipe.tags)
            updateRecipes { if (it.id == recipe.id) it.copy(cuisineFlag = flag) else it }
        }
    }

    private fun updateRecipes(transform: (SummarizedRecipeUiModel) -> SummarizedRecipeUiModel) {
        _uiState.update { state ->
            if (state !is HomeUiState.Data) state else state.copy(
                recipes = state.recipes.map(transform),
                promotedLanes = state.promotedLanes.map { it.copy(recipes = it.recipes.map(transform)) },
            )
        }
    }

    fun onAction(action: HomeAction) {
        when (action) {
            is HomeAction.RefreshRecipes -> loadRecipes(refresh = true)
            is HomeAction.ShowLocalPhoneMessage -> onLocalPhoneClick()
            is HomeAction.ShowTranslationMessage -> onTranslationClick()
            is HomeAction.ToggleFavorite -> favoriteClick(action.recipeId, action.recipeTitle)
            is HomeAction.ToggleGroceryList -> groceryListClick(action.recipeId, action.recipeTitle)
        }
    }

    private fun favoriteClick(recipeId: String, recipeTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isFavorite = favoriteRepository.updateFavorite(recipeId)
            updateRecipes { if (it.id == recipeId) it.copy(isFavorite = isFavorite) else it }
            if (isFavorite) {
                val result = snackbarHandler.showFavoriteMessage(recipeTitle)
                if (result == SnackbarResultUiModel.ActionPerformed) {
                    val restored = favoriteRepository.updateFavorite(recipeId)
                    updateRecipes { if (it.id == recipeId) it.copy(isFavorite = restored) else it }
                }
            }
        }
    }

    private fun groceryListClick(recipeId: String, recipeTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isInGroceryList = groceryListRepository.toggleInGroceryList(recipeId)
            updateRecipes { if (it.id == recipeId) it.copy(isInGroceryList = isInGroceryList) else it }
            if (isInGroceryList) {
                val result = snackbarHandler.showGroceryListMessage(recipeTitle)
                if (result == SnackbarResultUiModel.ActionPerformed) {
                    val restored = groceryListRepository.toggleInGroceryList(recipeId)
                    updateRecipes { if (it.id == recipeId) it.copy(isInGroceryList = restored) else it }
                }
            }
        }
    }

    private fun onLocalPhoneClick() {
        viewModelScope.launch(Dispatchers.IO) {
            snackbarHandler.showLocalPhoneMessage()
        }
    }

    private fun onTranslationClick() {
        viewModelScope.launch(Dispatchers.IO) {
            snackbarHandler.showTranslationMessage()
        }
    }
}
