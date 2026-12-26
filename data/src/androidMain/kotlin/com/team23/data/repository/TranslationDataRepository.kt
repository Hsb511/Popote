package com.team23.data.repository

import com.google.mlkit.common.MlKitException
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.team23.domain.preference.model.SupportedLocale
import com.team23.domain.recipe.model.IngredientDomainModel
import com.team23.domain.recipe.model.LanguageDomainModel
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.translation.TranslationRepository
import kotlinx.coroutines.tasks.await
import java.util.Locale

internal class TranslationDataRepository : TranslationRepository {

    override suspend fun translate(
        summarizedRecipe: RecipeDomainModel.Summarized,
        locale: SupportedLocale
    ): RecipeDomainModel.Summarized {
        val source = when (summarizedRecipe.language) {
            LanguageDomainModel.ENGLISH -> TranslateLanguage.ENGLISH
            LanguageDomainModel.FRENCH -> TranslateLanguage.FRENCH
        }
        val target = when (locale) {
            SupportedLocale.English -> TranslateLanguage.ENGLISH
            SupportedLocale.French -> TranslateLanguage.FRENCH
            SupportedLocale.Device -> TranslateLanguage.fromLanguageTag(Locale.getDefault().language)
        }
        if (target == null || target == source) return summarizedRecipe

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(source)
            .setTargetLanguage(target)
            .build()

        return try {
            Translation.getClient(options).use { translator ->
                translator.downloadModelIfNeeded().await()
                val translatedTitle = translator.translate(summarizedRecipe.title).await()
                summarizedRecipe.copy(title = translatedTitle, isTranslated = true)
            }
        } catch (_: MlKitException) {
            // The original recipe is still usable if the model is unavailable offline.
            summarizedRecipe
        }
    }

    override suspend fun translate(
        fullRecipe: RecipeDomainModel.Full,
        locale: SupportedLocale
    ): RecipeDomainModel.Full {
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

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(source)
            .setTargetLanguage(target)
            .build()
        return try {
            Translation.getClient(options).use { translator ->
                translator.downloadModelIfNeeded().await()
                val translatedRecipe = translateFields(fullRecipe, fullRecipe.language, target) { translator.translate(it).await() }
                translatedRecipe.copy(isTranslated = true)
            }
        } catch (_: MlKitException) {
            // The original recipe is still usable if the model is unavailable offline.
            fullRecipe
        }
    }

    private suspend fun translateFields(
        fullRecipe: RecipeDomainModel.Full,
        from: LanguageDomainModel,
        to: String,
        translate: suspend (String) -> String,
    ): RecipeDomainModel.Full {
        val translations = mutableMapOf<String, String>()
        suspend fun text(value: String): String =
            if (value.isBlank()) value else translations.getOrPut(value) { translate(value) }

        return with(fullRecipe) {
            copy(
                title = text(title),
                ingredients = translateIngredients(ingredients, from, to, ::text),
                startingText = text(startingText),
                instructions = instructions.map { it.copy(label = text(it.label)) },
                endingText = text(endingText),
                sections = sections.map { it.copy(label = text(it.label)) },
            )
        }
    }

    private suspend fun translateIngredients(
        ingredients: List<IngredientDomainModel>,
        from: LanguageDomainModel,
        to: String,
        text: suspend (String) -> String,
    ) = ingredients.map { ingredient ->
        val label = text(ingredient.label)
        when (ingredient) {
            is IngredientDomainModel.WithoutQuantity -> ingredient.copy(label = label)
            is IngredientDomainModel.WithQuantity.WithoutUnit -> ingredient.copy(label = label)
            is IngredientDomainModel.WithQuantity.WithUnit -> ingredient.copy(
                label = label,
                unit = manuallyTranslateUnits(ingredient.unit, from, to) ?: text(ingredient.unit)
            )
        }
    }

    private fun manuallyTranslateUnits(ingredientUnit: String, from: LanguageDomainModel, to: String): String? = when (from) {
        LanguageDomainModel.FRENCH if to == "en" -> translateUnitFromFrToEn(ingredientUnit)
        LanguageDomainModel.ENGLISH if to == "fr" -> translateUnitFromEnToFr(ingredientUnit)
        else -> null
    }

    private fun translateUnitFromFrToEn(ingredientUnit: String): String? = when (ingredientUnit) {
        "L" -> "L"
        "g" -> "g"
        "c-à-s", "c. à s.", "c. à. s.", "c à s", "càs", "c à .s", "c à. s" -> "tbsp"
        "c-à-c", "c. à c.", "c. à. c.", "c à c", "càc", "c à .c", "c à. c" -> "tsp"
        else -> null
    }

    private fun translateUnitFromEnToFr(ingredientUnit: String): String? = when (ingredientUnit) {
        "g" -> "g"
        "cL" -> "cL"
        "L" -> "L"
        "mL" -> "mL"
        "tbsp", "table spoon" -> "c. à s."
        "tsp", "tea spoon" -> "c. à c."
        else -> null
    }
}
