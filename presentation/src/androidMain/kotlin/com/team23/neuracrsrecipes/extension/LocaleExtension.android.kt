package com.team23.neuracrsrecipes.extension

import java.util.Locale

actual fun getLocalLanguage(): String = Locale.getDefault().language

actual fun getLocalLanguageDisplayName(): String = Locale.getDefault().displayLanguage

actual fun getLanguageDisplayName(languageCode: String): String {
    val currentLocale = Locale.forLanguageTag(Locale.getDefault().toLanguageTag())
    return Locale.forLanguageTag(languageCode).getDisplayLanguage(currentLocale)
}
