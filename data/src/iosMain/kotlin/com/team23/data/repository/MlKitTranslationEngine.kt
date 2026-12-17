package com.team23.data.repository

import com.team23.data.translation.TranslationEngine

internal class MlKitTranslationEngine : TranslationEngine {
    override suspend fun translate(
        texts: List<String>,
        sourceLanguageTag: String,
        targetLanguageTag: String,
    ): List<String> = texts
}
