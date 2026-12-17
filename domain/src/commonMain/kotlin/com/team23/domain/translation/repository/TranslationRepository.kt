package com.team23.domain.translation.repository

interface TranslationRepository {

    suspend fun translate(
        texts: List<String>,
        sourceLanguageTag: String,
        targetLanguageTag: String,
    ): List<String>
}
