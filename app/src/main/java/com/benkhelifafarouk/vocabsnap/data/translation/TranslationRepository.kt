package com.benkhelifafarouk.vocabsnap.data.translation

enum class TranslationProvider {
    OFFLINE_DICTIONARY,
    ML_KIT_ON_DEVICE,
}

enum class TranslationFailureReason {
    EMPTY_INPUT,
    UNSUPPORTED_LANGUAGE,
    OFFLINE_WORD_NOT_FOUND,
    MODEL_UNAVAILABLE,
    UNKNOWN,
}

sealed interface TranslationResult {
    data class Success(
        val translatedText: String,
        val provider: TranslationProvider,
    ) : TranslationResult

    data class Unavailable(
        val reason: TranslationFailureReason,
    ) : TranslationResult
}

/**
 * Pluggable translation boundary. Swap in a remote API later without touching the UI
 * or history code; v0.1.0 ships a local dictionary plus an optional on-device fallback.
 */
interface TranslationRepository {
    suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): TranslationResult
}

/** Optional on-device translator (ML Kit in production, a fake in unit tests). */
interface MachineTranslationFallback {
    suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): String?
}
