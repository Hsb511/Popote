package com.team23.neuracrsrecipes.mapper

import com.team23.domain.preference.model.TranslationPreferences
import com.team23.neuracrsrecipes.model.uimodel.TranslationPreferencesUiModel

class TranslationPreferencesUiMapper {
    fun toUiModel(preferences: TranslationPreferences): TranslationPreferencesUiModel = when (preferences) {
        TranslationPreferences.Raw -> TranslationPreferencesUiModel.Raw
        is TranslationPreferences.WithLocale -> when (preferences.locale) {
            TranslationPreferences.WithLocale.Locale.Device -> TranslationPreferencesUiModel.Device
            TranslationPreferences.WithLocale.Locale.English -> TranslationPreferencesUiModel.English
            TranslationPreferences.WithLocale.Locale.French -> TranslationPreferencesUiModel.French
        }
    }

    fun toDomainModel(preferences: TranslationPreferencesUiModel): TranslationPreferences = when (preferences) {
        TranslationPreferencesUiModel.Raw -> TranslationPreferences.Raw
        TranslationPreferencesUiModel.Device -> TranslationPreferences.WithLocale(
            TranslationPreferences.WithLocale.Locale.Device
        )
        TranslationPreferencesUiModel.English -> TranslationPreferences.WithLocale(
            TranslationPreferences.WithLocale.Locale.English
        )
        TranslationPreferencesUiModel.French -> TranslationPreferences.WithLocale(
            TranslationPreferences.WithLocale.Locale.French
        )
    }
}
