package com.team23.domain.recipe.usecase

import com.team23.domain.preference.model.PreferenceDomainModel.Translation
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.repository.RecipeRepository
import com.team23.domain.tag.repository.TagRepository
import com.team23.domain.translation.TranslationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.transformLatest

@OptIn(ExperimentalCoroutinesApi::class)
class SearchSummarizedRecipesUseCase(
    private val recipeRepository: RecipeRepository,
    private val tagRepository: TagRepository,
    private val preferenceRepository: PreferenceRepository,
    private val translationRepository: TranslationRepository,
) {
    fun invoke(
        searchText: String,
        tagsList: List<String>,
    ): Flow<List<RecipeDomainModel.Summarized>> =
        combine(
            recipeRepository.getSummarizedRecipesBySearchText(searchText),
            tagRepository.getRecipeIdByTags(tagsList),
            preferenceRepository.getTranslationPreferences(),
        ) { recipes, tags, translationPref ->
            recipes
                .map { recipe -> translate(recipe, translationPref) }
                .filter { recipe -> tagsList.isEmpty() || tags.contains(recipe.id) }
                .sortedBy { it.title }
        }.transformLatest { recipes ->
            emit(recipes)

            val recipesWithCuisine = recipes.map { recipe ->
                val cuisineRegion = tagRepository.getCuisineRegion(recipe.id)
                recipe.copy(cuisineRegion = cuisineRegion)
            }

            emit(recipesWithCuisine)
        }

    private suspend fun translate(
        recipe: RecipeDomainModel.Summarized,
        preference: Translation,
    ): RecipeDomainModel.Summarized = when (preference) {
        is Translation.Raw -> recipe
        is Translation.WithLocale -> translationRepository.translate(recipe, preference.locale)
    }
}
