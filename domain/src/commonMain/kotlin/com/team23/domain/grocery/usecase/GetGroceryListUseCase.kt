package com.team23.domain.grocery.usecase

import com.team23.domain.grocery.model.GroceryDomainModel
import com.team23.domain.grocery.repository.GroceryListRepository
import com.team23.domain.preference.model.PreferenceDomainModel.Translation
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.domain.recipe.model.IngredientDomainModel
import com.team23.domain.translation.TranslationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetGroceryListUseCase(
    private val groceryListRepository: GroceryListRepository,
    private val preferenceRepository: PreferenceRepository,
    private val translationRepository: TranslationRepository,
) {
    fun invoke(): Flow<GroceryDomainModel> = combine(
        groceryListRepository.getGroceryListRecipes(),
        preferenceRepository.getTranslationPreferences(),
    ) { groceryRecipes, translationPref ->
        val translatedRecipes = groceryRecipes
            .map { recipe -> translate(recipe, translationPref) }
        val ingredients = translatedRecipes
            .flatMap(::applyServingsToIngredients)
            .mergeIngredients()
            .sortedBy { it.label.uppercase() }
            .map { ingredient ->
                GroceryDomainModel.Ingredient(ingredientDomainModel = ingredient)
            }

        GroceryDomainModel(recipes = translatedRecipes, ingredients = ingredients)
    }

    private suspend fun translate(
        groceryRecipe: GroceryDomainModel.Recipe,
        preference: Translation,
    ): GroceryDomainModel.Recipe = when (preference) {
        is Translation.Raw -> groceryRecipe
        is Translation.WithLocale -> {
            val translatedRecipe = translationRepository.translate(groceryRecipe.recipeDomainModel, preference.locale)
            groceryRecipe.copy(recipeDomainModel = translatedRecipe)
        }
    }

    private fun applyServingsToIngredients(
        groceryRecipe: GroceryDomainModel.Recipe,
    ): List<IngredientDomainModel> {
        val factor = groceryRecipe.servingsAmount.toFloat() / groceryRecipe.recipeDomainModel.servingsNumber.toFloat()
        return groceryRecipe.recipeDomainModel.ingredients.map { ingredient ->
            when (ingredient) {
                is IngredientDomainModel.WithoutQuantity -> ingredient
                is IngredientDomainModel.WithQuantity.WithoutUnit -> ingredient.copy(
                    quantity = ingredient.quantity * factor
                )
                is IngredientDomainModel.WithQuantity.WithUnit -> ingredient.copy(
                    quantity = ingredient.quantity * factor
                )
            }
        }
    }

    private fun List<IngredientDomainModel>.mergeIngredients(): List<IngredientDomainModel> {
        val result = mutableListOf<IngredientDomainModel>()

        for (ingredient in this) {
            when (ingredient) {
                is IngredientDomainModel.WithoutQuantity -> {
                    if (result.none { ingredient.shouldMergeWith(it) }) {
                        result += ingredient
                    }
                }

                is IngredientDomainModel.WithQuantity.WithoutUnit -> {
                    val index = result.indexOfFirst { ingredient.shouldMergeWith(it) }

                    if (index == -1) {
                        result += ingredient
                    } else {
                        val existing = result[index] as IngredientDomainModel.WithQuantity.WithoutUnit

                        result[index] = existing.copy(quantity = existing.quantity + ingredient.quantity)
                    }
                }

                is IngredientDomainModel.WithQuantity.WithUnit -> {
                    val index = result.indexOfFirst { ingredient.shouldMergeWith(it) }

                    if (index == -1) {
                        result += ingredient
                    } else {
                        val existing = result[index] as IngredientDomainModel.WithQuantity.WithUnit

                        result[index] = existing.copy(quantity = existing.quantity + ingredient.quantity)
                    }
                }
            }
        }

        return result
    }
}
