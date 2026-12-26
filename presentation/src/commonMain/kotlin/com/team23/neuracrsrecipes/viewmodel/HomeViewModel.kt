package com.team23.neuracrsrecipes.viewmodel

import com.team23.domain.favorite.repository.FavoriteRepository
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.preference.model.PreferenceDomainModel
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.domain.recipe.model.RecipeDomainModel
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
import com.team23.neuracrsrecipes.model.uimodel.PromotedLaneUiModel
import com.team23.neuracrsrecipes.model.uimodel.SnackbarResultUiModel
import com.team23.neuracrsrecipes.model.uimodel.SummarizedRecipeUiModel
import com.team23.neuracrsrecipes.model.uistate.HomeUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.getScopeName

class HomeViewModel(
    private val getAllSummarizedRecipesUseCase: GetAllSummarizedRecipesUseCase,
    private val getFullRecipeByIdUseCase: GetFullRecipeByIdUseCase,
    private val getPromotedLanesUseCase: GetPromotedLanesUseCase,
    private val overwriteAllSummarizedRecipesUseCase: OverwriteAllSummarizedRecipesUseCase,
    private val favoriteRepository: FavoriteRepository,
    private val groceryListRepository: GroceryListRepository,
    private val preferenceRepository: PreferenceRepository,
    private val summarizedRecipeUiMapper: SummarizedRecipeUiMapper,
    private val promotedLaneUiMapper: PromotedLaneUiMapper,
    private val tagUiMapper: TagUiMapper,
    private val viewModelScope: CoroutineScope,
    private val snackbarHandler: SnackbarHandler,
) {
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState

    private var translationPref: PreferenceDomainModel.Translation? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            viewModelScope.launch(Dispatchers.IO) {
                snackbarHandler.showStartLoading()
            }
            getAllSummarizedRecipesUseCase.invoke()
                .onFailure {
                    withContext(Dispatchers.Main) {
                        _uiState.value = HomeUiState.Error(
                            errorUiModel = ErrorUiModel(
                                message = "${it.getScopeName()} ${it.message}",
                                redirectToWebsite = {},
                            )
                        )
                    }
                }.onSuccess { data ->
                    val (recipes, newRecipesCount) = data
                    viewModelScope.launch(Dispatchers.IO) {
                        snackbarHandler.showLoadingRecipe(newRecipesCount)
                    }

                    translationPref = preferenceRepository.getTranslationPreferences().firstOrNull()

                    withContext(Dispatchers.Main) {
                        _uiState.value = HomeUiState.Data(
                            recipes = summarizedRecipeUiMapper.toUiModels(recipes, translationPref),
                            promotedLanes = getPromotedLaneUiModels(),
                        )
                    }
                    recipes.forEach { recipe ->
                        getFullRecipeByIdUseCase.invoke(recipe.id, translate = false).firstOrNull()?.getOrNull()?.let { fullRecipe ->
                            val currentState = _uiState.value
                            if (currentState is HomeUiState.Data) {
                                withContext(Dispatchers.Main) {
                                    _uiState.value = currentState.copy(
                                        recipes = updateRecipesWithCuisineFlag(currentState.recipes, fullRecipe),
                                        promotedLanes = currentState.promotedLanes.map { promotedLane ->
                                            promotedLane.copy(
                                                recipes = updateRecipesWithCuisineFlag(promotedLane.recipes, fullRecipe)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (newRecipesCount != 0) {
                        snackbarHandler.showLoadingEnded()
                    }
                }
        }
    }

    private fun updateRecipesWithCuisineFlag(recipes: List<SummarizedRecipeUiModel>, fullRecipe: RecipeDomainModel.Full): List<SummarizedRecipeUiModel> {
        return recipes.map { recipe ->
            if (recipe.id == fullRecipe.id) {
                recipe.copy(cuisineFlag = tagUiMapper.toFlagProperty(fullRecipe.tags))
            } else {
                recipe
            }
        }
    }

    private suspend fun getPromotedLaneUiModels(): List<PromotedLaneUiModel> =
        promotedLaneUiMapper.toPromotedLaneUiModels(getPromotedLanesUseCase.invoke(), translationPref)


    fun onAction(action: HomeAction) {
        when (action) {
            is HomeAction.RefreshRecipes -> refreshRecipes()
            is HomeAction.ShowLocalPhoneMessage -> onLocalPhoneClick()
            is HomeAction.ShowTranslationMessage -> onTranslationClick()
            is HomeAction.ToggleFavorite -> favoriteClick(action.recipeId, action.recipeTitle)
            is HomeAction.ToggleGroceryList -> groceryListClick(action.recipeId, action.recipeTitle)
        }
    }

    private fun favoriteClick(recipeId: String, recipeTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isFavorite = favoriteRepository.updateFavorite(recipeId)
            recomputeState(recipeId, toggleFavorite = true)
            if (isFavorite) {
                val result = snackbarHandler.showFavoriteMessage(recipeTitle)
                if (result == SnackbarResultUiModel.ActionPerformed) {
                    favoriteRepository.updateFavorite(recipeId)
                    recomputeState(recipeId, toggleFavorite = true)
                }
            }
        }
    }

    private fun groceryListClick(recipeId: String, recipeTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isInGroceryList = groceryListRepository.toggleInGroceryList(recipeId)
            recomputeState(recipeId, toggleGroceryList = true)
            if (isInGroceryList) {
                val result = snackbarHandler.showGroceryListMessage(recipeTitle)
                if (result == SnackbarResultUiModel.ActionPerformed) {
                    groceryListRepository.toggleInGroceryList(recipeId)
                    recomputeState(recipeId, toggleGroceryList = true)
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

    private fun refreshRecipes() {
        val currentState = _uiState.value
        if (currentState is HomeUiState.Data) {
            _uiState.value = currentState.copy(isRefreshing = true)
            viewModelScope.launch(Dispatchers.IO) {
                translationPref = preferenceRepository.getTranslationPreferences().firstOrNull()
                overwriteAllSummarizedRecipesUseCase.invoke()
                    .onFailure {
                        _uiState.value = currentState.copy(isRefreshing = false) }
                    .onSuccess { data ->
                        val (recipes, newRecipesCount) = data
                        snackbarHandler.showLoadingRecipe(newRecipesCount)
                        withContext(Dispatchers.Main) {
                            _uiState.value = HomeUiState.Data(
                                recipes = recipes.map { summarizedRecipeUiMapper.toUiModel(it, translationPref) },
                                promotedLanes = getPromotedLaneUiModels(),
                                isRefreshing = false
                            )
                        }
                        snackbarHandler.showLoadingEnded()
                    }
            }
        }
    }

    private suspend fun recomputeState(recipeId: String, toggleFavorite: Boolean = false, toggleGroceryList: Boolean = false) {
        val currentState = _uiState.value
        if (currentState is HomeUiState.Data) {
            val newRecipes = currentState.recipes.toMutableList()
            val recipe = newRecipes.first { recipe -> recipe.id == recipeId }
            val recipeIndex = newRecipes.indexOf(recipe)
            newRecipes.remove(recipe)
            newRecipes.add(recipeIndex, recipe.copy(
                isFavorite = if (toggleFavorite) !recipe.isFavorite else recipe.isFavorite,
                isInGroceryList = if (toggleGroceryList) !recipe.isInGroceryList else recipe.isInGroceryList
            ))
            _uiState.update {
                currentState.copy(recipes = newRecipes, promotedLanes = getPromotedLaneUiModels())
            }
        }
    }
}
