package com.team23.domain.preference.usecase

import com.team23.domain.preference.model.TranslationPreferences

class GetTranslationPreferencesUseCase {
    fun invoke(): TranslationPreferences = TranslationPreferences.Raw
}
