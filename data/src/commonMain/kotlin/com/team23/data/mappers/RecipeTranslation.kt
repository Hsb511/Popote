package com.team23.data.mappers

import com.team23.domain.recipe.model.IngredientDomainModel
import com.team23.domain.recipe.model.RecipeDomainModel

internal suspend fun RecipeDomainModel.Full.translateFields(
    translate: suspend (String) -> String,
): RecipeDomainModel.Full {
    val translations = mutableMapOf<String, String>()
    suspend fun text(value: String): String =
        if (value.isBlank()) value else translations.getOrPut(value) { translate(value) }

    return copy(
        title = text(title),
        ingredients = ingredients.map { ingredient ->
            val label = text(ingredient.label)
            when (ingredient) {
                is IngredientDomainModel.WithoutQuantity -> ingredient.copy(label = label)
                is IngredientDomainModel.WithQuantity.WithoutUnit -> ingredient.copy(label = label)
                is IngredientDomainModel.WithQuantity.WithUnit -> ingredient.copy(label = label, unit = text(ingredient.unit))
            }
        },
        startingText = text(startingText),
        instructions = instructions.map { it.copy(label = text(it.label)) },
        endingText = text(endingText),
        sections = sections.map { it.copy(label = text(it.label)) },
    )
}
