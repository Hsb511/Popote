package com.team23.data.repository

import com.google.mlkit.common.MlKitException
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.team23.data.mappers.translateFields
import com.team23.domain.preference.model.SupportedLocale
import com.team23.domain.recipe.model.LanguageDomainModel
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.translation.TranslationRepository
import kotlinx.coroutines.tasks.await
import java.util.Locale

internal class TranslationDataRepository : TranslationRepository {
    override suspend fun translate(fullRecipe: RecipeDomainModel.Full, locale: SupportedLocale): RecipeDomainModel.Full {
        val source = when (fullRecipe.language) {
            LanguageDomainModel.ENGLISH -> TranslateLanguage.ENGLISH
            LanguageDomainModel.FRENCH -> TranslateLanguage.FRENCH
        }
        val target = when (locale) {
            SupportedLocale.English -> TranslateLanguage.ENGLISH
            SupportedLocale.French -> TranslateLanguage.FRENCH
            SupportedLocale.Device -> TranslateLanguage.fromLanguageTag(Locale.getDefault().language)
        }
        if (target == null || target == source) return fullRecipe

        val options = TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
        return try {
            Translation.getClient(options).use { translator ->
                translator.downloadModelIfNeeded().await()
                fullRecipe.translateFields { translator.translate(it).await() }
            }
        } catch (_: MlKitException) {
            // The original recipe is still usable if the model is unavailable offline.
            fullRecipe
        }
    }
}
