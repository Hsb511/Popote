package com.team23.domain.preference.usecase

import com.team23.domain.preference.model.TranslationPreferences

class SetTranslationPreferencesUseCase {
    suspend fun invoke(preferences: TranslationPreferences) = Unit
}
