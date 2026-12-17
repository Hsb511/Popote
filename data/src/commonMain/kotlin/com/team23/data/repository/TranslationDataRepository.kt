package com.team23.data.repository

import com.team23.data.translation.TranslationEngine
import com.team23.domain.translation.repository.TranslationRepository

internal class TranslationDataRepository(
    private val translationEngine: TranslationEngine,
) : TranslationRepository {
    override suspend fun translate(
        texts: List<String>,
        sourceLanguageTag: String,
        targetLanguageTag: String,
    ): List<String> {
        if (texts.isEmpty()) return emptyList()
        if (sourceLanguageTag.primaryLanguage() == targetLanguageTag.primaryLanguage()) return texts

        val translatableIndexes = texts.indices.filter { texts[it].isNotBlank() }
        if (translatableIndexes.isEmpty()) return texts

        val translations = translationEngine.translate(
            texts = translatableIndexes.map(texts::get),
            sourceLanguageTag = sourceLanguageTag,
            targetLanguageTag = targetLanguageTag,
        )
        check(translations.size == translatableIndexes.size) {
            "Translation engine returned ${translations.size} results for ${translatableIndexes.size} texts"
        }

        val translatedByIndex = translatableIndexes.zip(translations).toMap()
        return texts.mapIndexed { index, text -> translatedByIndex[index] ?: text }
    }
}

private fun String.primaryLanguage(): String =
    substringBefore('-').substringBefore('_').lowercase()
