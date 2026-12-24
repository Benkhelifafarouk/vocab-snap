package com.benkhelifafarouk.vocabsnap.data.translation

import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer
import kotlinx.coroutines.CancellationException

/**
 * Resolves translations in a crash-proof, transparent order:
 * 1. bundled offline lexicon (instant, always available, richest data),
 * 2. optional [ContextProvider] (bundled context packs, later a remote API),
 * 3. optional on-device ML Kit translator (needs the language pack once),
 * 4. a typed Unavailable result that the UI turns into a friendly message.
 *
 * Every success carries the [TranslationProvider] that produced it, so the result card
 * can show an honest source badge.
 */
class DefaultTranslationRepository(
    private val fallback: MachineTranslationFallback? = null,
    private val contextProvider: ContextProvider? = null,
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

        val offline = OfflineDictionary.entry(cleaned, sourceLanguage)
        if (offline != null) {
            return TranslationResult.Success(
                provider = TranslationProvider.OFFLINE_DICTIONARY,
                entry = offline,
            )
        }

        val contextual = lookupContext(cleaned, sourceLanguage, targetLanguage)
        if (contextual != null) {
            return TranslationResult.Success(
                provider = TranslationProvider.CONTEXT_PACK,
                entry = contextual.toEntry(cleaned),
            )
        }

        val machine = fallback
            ?: return TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND)

        return try {
            val translated = machine.translate(cleaned, sourceLanguage, targetLanguage)?.trim()
            if (translated.isNullOrEmpty()) {
                TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND)
            } else {
                TranslationResult.Success(
                    provider = TranslationProvider.ML_KIT_ON_DEVICE,
                    entry = DictionaryEntry(source = cleaned, arabic = translated),
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            TranslationResult.Unavailable(TranslationFailureReason.MODEL_UNAVAILABLE)
        }
    }

    /** A failing context provider must never block the on-device fallback. */
    private suspend fun lookupContext(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): ContextEnrichment? {
        val provider = contextProvider ?: return null
        return try {
            provider.lookup(text, sourceLanguage, targetLanguage)
                ?.takeIf { it.translatedText.isNotBlank() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }
    }
}
