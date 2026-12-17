package com.team23.domain.recipe.usecase

import com.team23.domain.favorite.repository.FavoriteRepository
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.repository.RecipeRepository
import com.team23.domain.translation.usecase.ResolveTranslationTargetUseCase
import com.team23.domain.translation.usecase.TranslateRecipeUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetFullRecipeByIdUseCase(
    private val recipeRepository: RecipeRepository,
    private val favoriteRepository: FavoriteRepository,
    private val groceryListRepository: GroceryListRepository,
    private val resolveTranslationTargetUseCase: ResolveTranslationTargetUseCase,
    private val translateRecipeUseCase: TranslateRecipeUseCase,
) {
    fun invoke(recipeId: String, translate: Boolean = false): Flow<Result<RecipeDomainModel.Full>> =
        combine(
            favoriteRepository.isFavorite(recipeId),
            groceryListRepository.isInGroceryList(recipeId)
        ) { isFavorite, isInGroceryList ->
            runCatching {
                recipeRepository.loadFullRecipeByIdFromNeuracrIfNeeded(recipeId)
                val fullRecipe = recipeRepository.getFullRecipeById(recipeId)
                    ?: throw IllegalArgumentException("Impossible to load full recipe with id $recipeId")
                if (translate) {
                    val targetLanguageTag = resolveTranslationTargetUseCase.invoke(fullRecipe.language)
                    println("HUGO - targetLanguageTag: $targetLanguageTag")
                    val displayedRecipe = if (targetLanguageTag == null) {
                        fullRecipe
                    } else {
                        val translatedRecipe =  translateRecipeUseCase.invoke(fullRecipe, targetLanguageTag)
                        println("HUGO - translatedRecipe: $translatedRecipe")
                        fullRecipe
                    }
                    displayedRecipe.copy(
                        isFavorite = isFavorite,
                        isInGroceryList = isInGroceryList,
                    )
                } else {
                    fullRecipe.copy(
                        isFavorite = isFavorite,
                        isInGroceryList = isInGroceryList,
                    )
                }
            }
        }
}
