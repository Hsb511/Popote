package com.team23.domain.translation.usecase

import com.team23.domain.locale_info.LocaleProvider
import com.team23.domain.preference.model.PreferenceDomainModel
import com.team23.domain.preference.repository.PreferenceRepository
import com.team23.domain.recipe.model.LanguageDomainModel
import kotlinx.coroutines.flow.firstOrNull

class ResolveTranslationTargetUseCase(
    private val preferenceRepository: PreferenceRepository,
    private val localeProvider: LocaleProvider,
) {
    suspend fun invoke(sourceLanguage: LanguageDomainModel): String? {
        val preference = preferenceRepository.getTranslationPreferences().firstOrNull()
            ?: return null

        val targetLanguageTag = when (preference) {
            PreferenceDomainModel.Translation.Raw -> return null
            is PreferenceDomainModel.Translation.WithLocale -> when (preference.locale) {
                PreferenceDomainModel.Translation.WithLocale.Locale.Device ->
                    localeProvider.currentLanguageTag()
                PreferenceDomainModel.Translation.WithLocale.Locale.English -> ENGLISH_LANGUAGE_TAG
                PreferenceDomainModel.Translation.WithLocale.Locale.French -> FRENCH_LANGUAGE_TAG
            }
        }

        return targetLanguageTag.takeUnless {
            it.primaryLanguage() == sourceLanguage.toLanguageTag()
        }
    }
}

private fun LanguageDomainModel.toLanguageTag(): String = when (this) {
    LanguageDomainModel.ENGLISH -> ENGLISH_LANGUAGE_TAG
    LanguageDomainModel.FRENCH -> FRENCH_LANGUAGE_TAG
}

private fun String.primaryLanguage(): String =
    substringBefore('-').substringBefore('_').lowercase()

private const val ENGLISH_LANGUAGE_TAG = "en"
private const val FRENCH_LANGUAGE_TAG = "fr"
