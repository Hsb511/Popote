package com.team23.neuracrsrecipes.mapper

import com.team23.domain.preference.model.PreferenceDomainModel
import com.team23.domain.recipe.model.LanguageDomainModel
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.recipe.model.RecipeDomainModel.Source
import com.team23.neuracrsrecipes.model.property.FlagProperty
import com.team23.neuracrsrecipes.model.uimodel.SummarizedRecipeUiModel

class SummarizedRecipeUiMapper(
    private val imageUiMapper: ImageUiMapper,
    private val tagUiMapper: TagUiMapper,
) {

    fun toUiModels(summarizedRecipes: List<RecipeDomainModel.Summarized>, translationPref: PreferenceDomainModel.Translation?) =
        summarizedRecipes.map { toUiModel(it, translationPref) }

    fun toUiModel(summarizedRecipe: RecipeDomainModel.Summarized, translationPref: PreferenceDomainModel.Translation?) = with(summarizedRecipe) {
        SummarizedRecipeUiModel(
            id = id,
            title = title,
            imageProperty = imageUiMapper.toImageProperty(imageUrl, title),
            languageFlag = when (language) {
                LanguageDomainModel.ENGLISH -> FlagProperty.UK_US
                LanguageDomainModel.FRENCH -> FlagProperty.FRENCH
            },
            showLanguageFlag = translationPref !is PreferenceDomainModel.Translation.WithLocale,
            isFavorite = isFavorite,
            isLocallySaved = source is Source.Local.Saved,
            isInGroceryList = isInGroceryList,
            cuisineFlag = cuisineRegion?.let { tagUiMapper.toFlagProperty(it) },
            isTranslated = isTranslated,
        )
    }
}
