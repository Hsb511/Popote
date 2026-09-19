package com.team23.neuracrsrecipes.mapper

import com.team23.domain.preference.model.PreferenceDomainModel.Translation
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel

class TranslationPreferencesUiMapper {
    fun toUiModel(preferences: Translation): TranslationPreferencesUiModel = when (preferences) {
        Translation.Raw -> TranslationPreferencesUiModel.Raw
        is Translation.WithLocale -> when (preferences.locale) {
            Translation.WithLocale.Locale.Device -> TranslationPreferencesUiModel.Device
            Translation.WithLocale.Locale.English -> TranslationPreferencesUiModel.English
            Translation.WithLocale.Locale.French -> TranslationPreferencesUiModel.French
        }
    }

    fun toDomainModel(preferences: TranslationPreferencesUiModel): Translation = when (preferences) {
        TranslationPreferencesUiModel.Raw -> Translation.Raw
        TranslationPreferencesUiModel.Device -> Translation.WithLocale(
            Translation.WithLocale.Locale.Device
        )
        TranslationPreferencesUiModel.English -> Translation.WithLocale(
            Translation.WithLocale.Locale.English
        )
        TranslationPreferencesUiModel.French -> Translation.WithLocale(
            Translation.WithLocale.Locale.French
        )
    }
}
