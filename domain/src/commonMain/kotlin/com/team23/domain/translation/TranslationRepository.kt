package com.team23.domain.translation

import com.team23.domain.preference.model.SupportedLocale
import com.team23.domain.recipe.model.RecipeDomainModel

interface TranslationRepository {

    suspend fun translate(summarizedRecipe: RecipeDomainModel.Summarized, locale: SupportedLocale): RecipeDomainModel.Summarized
    suspend fun translate(fullRecipe: RecipeDomainModel.Full, locale: SupportedLocale): RecipeDomainModel.Full
}
