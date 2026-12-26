package com.team23.neuracrsrecipes.mapper

import com.team23.domain.recipe.model.PromotedLaneDomainModel
import com.team23.neuracrsrecipes.model.uimodel.PromotedLaneUiModel
import com.team23.domain.preference.model.PreferenceDomainModel

class PromotedLaneUiMapper(
    private val summarizedRecipeUiMapper: SummarizedRecipeUiMapper,
) {

    fun toPromotedLaneUiModels(lanes: List<PromotedLaneDomainModel>, translationPref: PreferenceDomainModel.Translation?): List<PromotedLaneUiModel> =
        lanes.map { toPromotedLaneUiModel(it, translationPref) }

    fun toPromotedLaneUiModel(lane: PromotedLaneDomainModel, translationPref: PreferenceDomainModel.Translation?): PromotedLaneUiModel =
        PromotedLaneUiModel(
            type = toUiType(lane.type),
            recipes = lane.recipes.map { summarizedRecipeUiMapper.toUiModel(it, translationPref) },
        )

    private fun toUiType(type: PromotedLaneDomainModel.Type): PromotedLaneUiModel.Type = when(type) {
        PromotedLaneDomainModel.Type.Seasonal -> PromotedLaneUiModel.Type.Seasonal
        PromotedLaneDomainModel.Type.Vegetarian -> PromotedLaneUiModel.Type.Vegetarian
        PromotedLaneDomainModel.Type.Vegan -> PromotedLaneUiModel.Type.Vegan
    }
}
