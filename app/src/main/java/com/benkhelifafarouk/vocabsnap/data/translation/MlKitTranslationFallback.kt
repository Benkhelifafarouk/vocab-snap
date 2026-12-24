package com.benkhelifafarouk.vocabsnap.data.translation

import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * ML Kit on-device translation fallback. The first request for a language pair may
 * download a language pack (requires a connection); afterwards translation works
 * on-device. Any failure is thrown to DefaultTranslationRepository, which degrades
 * gracefully instead of crashing the app.
 */
class MlKitTranslationFallback : MachineTranslationFallback {
    private val translators = ConcurrentHashMap<String, Translator>()

    override suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): String? {
        val source = mlKitLanguage(sourceLanguage) ?: return null
        val target = mlKitLanguage(targetLanguage) ?: return null
        val key = "$source>$target"
        val translator = translators.getOrPut(key) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(source)
                    .setTargetLanguage(target)
                    .build(),
            )
        }
        translator.downloadModelIfNeeded().awaitResult()
        return translator.translate(text).awaitResult()
    }

    private fun mlKitLanguage(languageTag: String): String? = when (languageTag) {
        Languages.GERMAN -> TranslateLanguage.GERMAN
        Languages.ENGLISH -> TranslateLanguage.ENGLISH
        Languages.FRENCH -> TranslateLanguage.FRENCH
        Languages.SPANISH -> TranslateLanguage.SPANISH
        Languages.ITALIAN -> TranslateLanguage.ITALIAN
        Languages.TURKISH -> TranslateLanguage.TURKISH
        Languages.ARABIC -> TranslateLanguage.ARABIC
        else -> null
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { value ->
            if (continuation.isActive) continuation.resume(value)
        }
        addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
        }
        addOnCanceledListener {
            if (continuation.isActive) continuation.cancel()
        }
    }
}
