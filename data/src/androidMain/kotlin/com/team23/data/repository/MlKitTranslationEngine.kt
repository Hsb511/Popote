package com.team23.data.repository

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.team23.data.translation.TranslationEngine
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal class MlKitTranslationEngine : TranslationEngine {
    override suspend fun translate(
        texts: List<String>,
        sourceLanguageTag: String,
        targetLanguageTag: String,
    ): List<String> {
        val sourceLanguage = sourceLanguageTag.toMlKitLanguage()
        val targetLanguage = targetLanguageTag.toMlKitLanguage()

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLanguage)
            .setTargetLanguage(targetLanguage)
            .build()
        val translator = Translation.getClient(options)

        return translator.use { translator ->
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            texts.map { text -> translator.translate(text).await() }
        }
    }
}

private fun String.toMlKitLanguage(): String =
    requireNotNull(TranslateLanguage.fromLanguageTag(this)) {
        "Unsupported translation language tag: $this"
    }

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result ->
        if (continuation.isActive) continuation.resume(result)
    }
    addOnFailureListener { exception ->
        if (continuation.isActive) continuation.resumeWithException(exception)
    }
    addOnCanceledListener {
        continuation.cancel()
    }
}
