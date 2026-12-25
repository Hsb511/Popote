package com.team23.domain.recipe.usecase

import com.team23.domain.preference.model.PreferenceDomainModel.Translation
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.repository.RecipeRepository
import com.team23.domain.translation.TranslationRepository
import kotlinx.coroutines.flow.firstOrNull

class GetAllSummarizedRecipesUseCase(
    private val recipeRepository: RecipeRepository,
    private val preferenceRepository: PreferenceRepository,
    private val translationRepository: TranslationRepository,
) {
    suspend fun invoke(): Result<Pair<List<RecipeDomainModel.Summarized>, Int>> = runCatching {
        val currentCount = recipeRepository.getCountSummarizedRecipes()
        recipeRepository.loadAllSummarizedRecipesIfNeeded()

        val preference = preferenceRepository.getTranslationPreferences().firstOrNull() ?: Translation.Raw

        val recipes = recipeRepository.getAllSummarizedRecipes()
            .map { recipe -> translate(recipe, preference) }
            .sortedBy { recipe -> recipe.date }
            .reversed()
        val newRecipesCount = recipes.size - currentCount
        Pair(recipes, newRecipesCount)
    }

    private suspend fun translate(
        recipe: RecipeDomainModel.Summarized,
        preference: Translation,
    ): RecipeDomainModel.Summarized = when (preference) {
        is Translation.Raw -> recipe
        is Translation.WithLocale -> translationRepository.translate(recipe, preference.locale)
    }
}
