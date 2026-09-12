package com.team23.domain.preference.model

sealed interface TranslationPreferences {
    data object Raw : TranslationPreferences

    data class WithLocale(
        val locale: Locale,
    ) : TranslationPreferences {
        enum class Locale { Device, English, French }
    }
}
