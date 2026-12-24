package com.benkhelifafarouk.vocabsnap.data.translation

import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer
import kotlinx.coroutines.CancellationException

/**
 * Resolves translations in a crash-proof order:
 * 1. bundled offline dictionary (instant, always available),
 * 2. optional on-device ML Kit translator (needs the language pack once),
 * 3. a typed Unavailable result that the UI turns into a friendly message.
 */
class DefaultTranslationRepository(
    private val fallback: MachineTranslationFallback? = null,
) : TranslationRepository {

    override suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): TranslationResult {
        val cleaned = TextNormalizer.cleanQuery(text)
        if (cleaned.isEmpty()) {
            return TranslationResult.Unavailable(TranslationFailureReason.EMPTY_INPUT)
        }
        if (targetLanguage != Languages.ARABIC || !Languages.isSupportedSource(sourceLanguage)) {
            return TranslationResult.Unavailable(TranslationFailureReason.UNSUPPORTED_LANGUAGE)
        }

        val offline = OfflineDictionary.lookup(cleaned, sourceLanguage)
        if (offline != null) {
            return TranslationResult.Success(offline, TranslationProvider.OFFLINE_DICTIONARY)
        }

        val machine = fallback
            ?: return TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND)

        return try {
            val translated = machine.translate(cleaned, sourceLanguage, targetLanguage)?.trim()
            if (translated.isNullOrEmpty()) {
                TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND)
            } else {
                TranslationResult.Success(translated, TranslationProvider.ML_KIT_ON_DEVICE)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            TranslationResult.Unavailable(TranslationFailureReason.MODEL_UNAVAILABLE)
        }
    }
}
