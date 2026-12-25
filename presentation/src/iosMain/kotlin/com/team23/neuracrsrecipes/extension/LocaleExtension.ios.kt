package com.team23.neuracrsrecipes.extension

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode
import platform.Foundation.NSLocaleLanguageCode

actual fun getLocalLanguage(): String = NSLocale.currentLocale.languageCode

actual fun getLocalLanguageDisplayName(): String = NSLocale.currentLocale
    .displayNameForKey(NSLocaleLanguageCode, NSLocale.currentLocale.languageCode)
    ?: NSLocale.currentLocale.languageCode

actual fun getLanguageDisplayName(languageCode: String): String = NSLocale.currentLocale
    .displayNameForKey(NSLocaleLanguageCode, languageCode)
    ?: languageCode
