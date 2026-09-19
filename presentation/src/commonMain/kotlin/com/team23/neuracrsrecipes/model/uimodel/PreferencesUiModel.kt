package com.team23.neuracrsrecipes.model.uimodel

data class PreferencesUiModel(
    val nickname: String? = null,
    val translationPreferences: TranslationPreferencesUiModel = TranslationPreferencesUiModel.Raw,
)
