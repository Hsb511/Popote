package com.team23.neuracrsrecipes.mapper

import com.team23.domain.preference.model.PreferenceDomainModel.Translation
import com.team23.domain.preference.model.SupportedLocale
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel

class TranslationPreferencesUiMapper {
    fun toUiModel(preferences: Translation): TranslationPreferencesUiModel = when (preferences) {
        Translation.Raw -> TranslationPreferencesUiModel.Raw
        is Translation.WithLocale -> when (preferences.locale) {
            SupportedLocale.Device -> TranslationPreferencesUiModel.Device
            SupportedLocale.English -> TranslationPreferencesUiModel.English
            SupportedLocale.French -> TranslationPreferencesUiModel.French
        }
    }

    fun toDomainModel(preferences: TranslationPreferencesUiModel): Translation = when (preferences) {
        TranslationPreferencesUiModel.Raw -> Translation.Raw
        TranslationPreferencesUiModel.Device -> Translation.WithLocale(
            SupportedLocale.Device
        )
        TranslationPreferencesUiModel.English -> Translation.WithLocale(
            SupportedLocale.English
        )
        TranslationPreferencesUiModel.French -> Translation.WithLocale(
            SupportedLocale.French
        )
    }
}
