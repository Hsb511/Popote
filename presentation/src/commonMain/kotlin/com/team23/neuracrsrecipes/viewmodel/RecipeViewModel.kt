package com.team23.neuracrsrecipes.viewmodel

import androidx.compose.runtime.mutableStateOf
import com.team23.domain.favorite.repository.FavoriteRepository
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.recipe.usecase.DeleteRecipeUseCase
import com.team23.domain.recipe.usecase.GetFullRecipeByIdUseCase
import com.team23.domain.recipe.usecase.SetRecipeBackToTempUseCase
import com.team23.neuracrsrecipes.extension.toCleanRecipeId
import com.team23.neuracrsrecipes.extension.toReadableQuantity
import com.team23.neuracrsrecipes.extension.toUrlRecipeId
import com.team23.neuracrsrecipes.handler.SnackbarHandler
import com.team23.neuracrsrecipes.handler.UiActionHandler
import com.team23.neuracrsrecipes.mapper.RecipeUiMapper
import com.team23.neuracrsrecipes.model.action.RecipeAction
import com.team23.neuracrsrecipes.model.action.UiAction
import com.team23.neuracrsrecipes.model.uimodel.ErrorUiModel
import com.team23.neuracrsrecipes.model.uimodel.IngredientUiModel
import com.team23.neuracrsrecipes.model.uimodel.RecipeUiModel
import com.team23.neuracrsrecipes.model.uimodel.SnackbarResultUiModel
import com.team23.neuracrsrecipes.model.uistate.RecipeUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.getScopeName
import kotlin.time.Duration.Companion.seconds

class RecipeViewModel(
    private val getFullRecipeByIdUseCase: GetFullRecipeByIdUseCase,
    private val setRecipeBackToTempUseCase: SetRecipeBackToTempUseCase,
    private val deleteRecipeUseCase: DeleteRecipeUseCase,
    private val favoriteRepository: FavoriteRepository,
    private val groceryListRepository: GroceryListRepository,
    private val recipeUiMapper: RecipeUiMapper,
    private val viewModelScope: CoroutineScope,
    private val snackbarHandler: SnackbarHandler,
    private val uiActionHandler: UiActionHandler,
) {

    private val _uiState = MutableStateFlow<RecipeUiState>(RecipeUiState.Loading)
    val uiState: StateFlow<RecipeUiState> = _uiState
    val currentServingsAmount = mutableStateOf(0)
    private lateinit var defaultIngredients: List<IngredientUiModel>
    private var recipeJob: Job? = null

    suspend fun getRecipe(
        sanitizedRecipeId: String?,
        wasTranslated: Boolean = false,
        translate: Boolean = true,
    ) = coroutineScope {
        recipeJob?.cancel()
        if (sanitizedRecipeId == null) {
            _uiState.value = RecipeUiState.Error(createErrorUiModel("The recipe link is invalid"))
            return@coroutineScope
        }

        recipeJob = launch {
            val loadingJob = launch {
                if (_uiState.value != RecipeUiState.Loading) {
                    delay(1.seconds)
                    _uiState.value = RecipeUiState.Loading
                }
            }

            var firstRecipe = true
            getFullRecipeByIdUseCase.invoke(sanitizedRecipeId.toUrlRecipeId(), translate)
                .onCompletion { loadingJob.cancel() }
                .collect { result ->
                    loadingJob.cancel()
                    result.onSuccess { fullRecipe ->
                        val recipeUiModel = recipeUiMapper.toRecipeUiModel(fullRecipe)
                        if (firstRecipe) {
                            currentServingsAmount.value = recipeUiModel.defaultServingsAmount
                            firstRecipe = false
                        }
                        defaultIngredients = recipeUiModel.ingredients
                        _uiState.value = RecipeUiState.Data(recipeUiModel.copy(
                            isTranslated = recipeUiModel.isTranslated || wasTranslated,
                            isTranslationActive = translate,
                        ))
                    }.onFailure {
                        _uiState.value = RecipeUiState.Error(
                            createErrorUiModel("${it.getScopeName()} ${it.message}")
                        )
                    }
                }
        }
    }

    fun onAction(action: RecipeAction) {
        when (action) {
            is RecipeAction.AddOneServing -> addOneService()
            is RecipeAction.ShowLocalPhoneMessage -> onLocalPhoneClick()
            is RecipeAction.SubtractOneServing -> subtractOneService()
            is RecipeAction.ToggleFavorite -> favoriteClick(action.recipe)
            is RecipeAction.UpdateServingsAmount -> updateRecipeData(action.newAmount)
            is RecipeAction.ToggleGroceryList -> toggleGroceryList(action.recipe)
            is RecipeAction.ToggleTranslation -> toggleTranslation(action.isActive)
        }
    }

    private fun addOneService() {
        if (currentServingsAmount.value < 999) {
            currentServingsAmount.value++
        }
        updateRecipeData()
    }

    private fun subtractOneService() {
        if (currentServingsAmount.value > 1) {
            currentServingsAmount.value--
        }
        updateRecipeData()
    }

    private fun updateRecipeData(newServingsAmount: String) {
        newServingsAmount.toIntOrNull()?.let { newServingsAmountInt ->
            currentServingsAmount.value = when {
                newServingsAmountInt < 1 -> 1
                newServingsAmountInt > 999 -> 999
                else -> newServingsAmountInt
            }
            updateRecipeData()
        }
    }

    private fun favoriteClick(recipe: RecipeUiModel) {
        viewModelScope.launch(Dispatchers.IO) {
            favoriteRepository.updateFavorite(recipe.id)
            if (!recipe.isFavorite) {
                val result = snackbarHandler.showFavoriteMessage(recipe.title)
                if (result == SnackbarResultUiModel.ActionPerformed) {
                    favoriteRepository.updateFavorite(recipe.id)
                }
            }
        }
    }

    private fun toggleGroceryList(recipe: RecipeUiModel) {
        viewModelScope.launch(Dispatchers.IO) {
            groceryListRepository.toggleInGroceryList(recipe.id)
            if (!recipe.isInGroceryList) {
                val result = snackbarHandler.showGroceryListMessage(recipe.title)
                if (result == SnackbarResultUiModel.ActionPerformed) {
                    groceryListRepository.toggleInGroceryList(recipe.id)
                }
            }
        }
    }

    private fun onLocalPhoneClick() {
        viewModelScope.launch(Dispatchers.IO) {
            snackbarHandler.showLocalPhoneMessage()
        }
    }

    fun onUpdateLocalRecipe(navigateAdd: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val recipe: RecipeUiModel =
                (_uiState.value as? RecipeUiState.Data)?.recipe ?: return@launch
            setRecipeBackToTempUseCase.invoke(recipeId = recipe.id)
            withContext(Dispatchers.Main) {
                navigateAdd()
            }
        }
    }

    fun onDeleteLocalRecipe(navigateHome: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val recipe: RecipeUiModel =
                (_uiState.value as? RecipeUiState.Data)?.recipe ?: return@launch
            val hasRecipeBeenDeleted = deleteRecipeUseCase.invoke(recipe.id)

            if (hasRecipeBeenDeleted) {
                withContext(Dispatchers.Main) {
                    navigateHome()
                    snackbarHandler.showRecipeHasBeenDeleted(recipe.title)
                }
            } else {
                snackbarHandler.showRecipeHasNotBeenDeleted(recipe.title)
            }
        }
    }

    private fun updateRecipeData() {
        val currentRecipeState = _uiState.value
        if (currentRecipeState is RecipeUiState.Data) {
            val recipeWithQuantitiesUpdated = with(currentRecipeState.recipe) {
                copy(
                    ingredients = ingredients.map { ingredientUiModel ->
                        val defaultIngredient =
                            defaultIngredients.firstOrNull { it.label == ingredientUiModel.label }
                        ingredientUiModel.copy(quantity = defaultIngredient?.quantity?.let { quantity ->
                            val floatQuantity = quantity.replace(",", ".").toFloat()
                            val floatQuantityWithRatio =
                                floatQuantity * currentServingsAmount.value / defaultServingsAmount
                            floatQuantityWithRatio.toReadableQuantity()
                        })
                    }
                )
            }

            _uiState.value = RecipeUiState.Data(recipeWithQuantitiesUpdated)
        }
    }

    private fun createErrorUiModel(message: String): ErrorUiModel = ErrorUiModel(
        message = message,
        redirectToWebsite = { uiActionHandler.handle(UiAction.RedirectToWebsite) },
    )

    private fun toggleTranslation(isActive: Boolean) {
        val currentState = _uiState.value as? RecipeUiState.Data ?: return

        viewModelScope.launch {
            getRecipe(
                sanitizedRecipeId = currentState.recipe.id.toCleanRecipeId(),
                wasTranslated = true,
                translate = !isActive,
            )
        }
    }
}
