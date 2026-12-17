package com.team23.data.translation

internal interface TranslationEngine {
    suspend fun translate(
        texts: List<String>,
        sourceLanguageTag: String,
        targetLanguageTag: String,
    ): List<String>
}
