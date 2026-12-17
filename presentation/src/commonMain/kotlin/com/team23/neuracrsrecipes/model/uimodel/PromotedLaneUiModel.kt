package com.team23.neuracrsrecipes.model.uimodel

import androidx.compose.runtime.Immutable
import com.team23.presentation.Res
import com.team23.presentation.home_seasonal_section_title
import com.team23.presentation.home_vegan_section_title
import com.team23.presentation.home_vegetarian_section_title
import org.jetbrains.compose.resources.StringResource

@Immutable
data class PromotedLaneUiModel(
    val type: Type,
    val recipes: List<SummarizedRecipeUiModel>,
) {
    enum class Type(val title: StringResource) {
        Seasonal(Res.string.home_seasonal_section_title),
        Vegetarian(Res.string.home_vegetarian_section_title),
        Vegan(Res.string.home_vegan_section_title)
    }
}
