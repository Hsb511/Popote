package com.team23.domain.recipe.usecase

import com.team23.domain.favorite.repository.FavoriteRepository
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.preference.model.PreferenceDomainModel
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.repository.RecipeRepository
import com.team23.domain.translation.TranslationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest

class GetFullRecipeByIdUseCase(
    private val recipeRepository: RecipeRepository,
    private val favoriteRepository: FavoriteRepository,
    private val groceryListRepository: GroceryListRepository,
    private val preferenceRepository: PreferenceRepository,
    private val translationRepository: TranslationRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun invoke(recipeId: String, translate: Boolean = true): Flow<Result<RecipeDomainModel.Full>> {
        val preferences = if (translate) {
            preferenceRepository.getTranslationPreferences()
        } else {
            flowOf(PreferenceDomainModel.Translation.Raw)
        }
        val recipeContent = preferences.distinctUntilChanged().mapLatest { preference ->
            try {
                recipeRepository.loadFullRecipeByIdFromNeuracrIfNeeded(recipeId)
                val recipe = requireNotNull(recipeRepository.getFullRecipeById(recipeId)) {
                    "Impossible to load full recipe with id $recipeId"
                }
                val localizedRecipe = when (preference) {
                    PreferenceDomainModel.Translation.Raw -> recipe
                    is PreferenceDomainModel.Translation.WithLocale -> translationRepository.translate(recipe, preference.locale)
                }
                Result.success(localizedRecipe)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        return combine(
            recipeContent,
            favoriteRepository.isFavorite(recipeId),
            groceryListRepository.isInGroceryList(recipeId),
        ) { result, isFavorite, isInGroceryList ->
            result.map { it.copy(isFavorite = isFavorite, isInGroceryList = isInGroceryList) }
        }
    }
}
