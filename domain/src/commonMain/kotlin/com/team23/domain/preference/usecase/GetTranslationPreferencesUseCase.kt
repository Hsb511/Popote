package com.team23.domain.preference.usecase

import com.team23.domain.preference.model.TranslationPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class GetTranslationPreferencesUseCase {
    fun invoke(): Flow<TranslationPreferences> = flowOf(TranslationPreferences.Raw)
}
