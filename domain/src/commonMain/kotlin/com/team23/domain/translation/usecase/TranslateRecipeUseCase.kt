package com.team23.domain.translation.usecase

import com.team23.domain.recipe.model.IngredientDomainModel
import com.team23.domain.recipe.model.LanguageDomainModel
import com.team23.domain.recipe.model.RecipeDomainModel
import com.team23.domain.translation.repository.TranslationRepository

class TranslateRecipeUseCase(
    private val translationRepository: TranslationRepository,
) {
    suspend fun invoke(
        recipe: RecipeDomainModel.Full,
        targetLanguageTag: String,
    ): RecipeDomainModel.Full {
        println("HUGO - TranslateRecipeUseCase.invoke")
        val texts = buildList {
            add(recipe.title)
            addAll(recipe.ingredients.map { it.label })
            add(recipe.startingText)
            addAll(recipe.instructions.map { it.label })
            add(recipe.endingText)
            addAll(recipe.sections.map { it.label })
        }
        val translations = translationRepository.translate(
            texts = texts,
            sourceLanguageTag = recipe.language.toLanguageTag(),
            targetLanguageTag = targetLanguageTag,
        ).iterator()

        return recipe.copy(
            title = translations.next(),
            ingredients = recipe.ingredients.map { it.withLabel(translations.next()) },
            startingText = translations.next(),
            instructions = recipe.instructions.map { it.copy(label = translations.next()) },
            endingText = translations.next(),
            sections = recipe.sections.map { it.copy(label = translations.next()) },
        )
    }
}

private fun LanguageDomainModel.toLanguageTag(): String = when (this) {
    LanguageDomainModel.ENGLISH -> "en"
    LanguageDomainModel.FRENCH -> "fr"
}

private fun IngredientDomainModel.withLabel(label: String): IngredientDomainModel = when (this) {
    is IngredientDomainModel.WithoutQuantity -> copy(label = label)
    is IngredientDomainModel.WithQuantity.WithoutUnit -> copy(label = label)
    is IngredientDomainModel.WithQuantity.WithUnit -> copy(label = label)
}
