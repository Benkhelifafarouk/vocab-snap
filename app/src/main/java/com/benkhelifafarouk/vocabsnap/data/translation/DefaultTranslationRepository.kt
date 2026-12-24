package com.benkhelifafarouk.vocabsnap.data.translation

import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer
import kotlinx.coroutines.CancellationException

/**
 * Resolves translations in a crash-proof, transparent order:
 * 1. bundled offline lexicon (instant, always available, richest data) — German/English
 *    for foreign -> Arabic, and the same lexicons reversed for Arabic -> German/English,
 * 2. optional [ContextProvider] (bundled context packs, later a remote API) in either
 *    direction it supports,
 * 3. optional on-device ML Kit translator (needs the language pack once),
 * 4. a typed Unavailable result that the UI turns into a friendly message.
 *
 * Every success carries the [TranslationProvider] that produced it, so the result card
 * can show an honest source badge. Machine output is always sanitized before use and a
 * blank response is treated as missing, never saved.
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
        if (!Languages.isSupportedPair(sourceLanguage, targetLanguage)) {
            return TranslationResult.Unavailable(TranslationFailureReason.UNSUPPORTED_LANGUAGE)
        }

        val offline = offlineEntry(cleaned, sourceLanguage, targetLanguage)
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
            ?: return TranslationResult.Unavailable(missingReason(sourceLanguage, targetLanguage))

        return try {
            val translated = TranslationSanitizer.sanitize(
                machine.translate(cleaned, sourceLanguage, targetLanguage),
            )
            if (translated == null) {
                TranslationResult.Unavailable(missingReason(sourceLanguage, targetLanguage))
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

    /** Bundled lexicon: forward for foreign -> Arabic, reversed for Arabic -> German/English. */
    private fun offlineEntry(
        cleaned: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): DictionaryEntry? {
        val entry = if (targetLanguage == Languages.ARABIC) {
            OfflineDictionary.entry(cleaned, sourceLanguage)
        } else {
            OfflineDictionary.reverseEntry(cleaned, targetLanguage)
        }
        return entry?.takeIf { it.arabic.isNotBlank() }
    }

    /**
     * Explains why nothing could be produced: pairs without a bundled lexicon need the
     * on-device language pack, while de/en pairs simply don't know the word offline.
     */
    private fun missingReason(sourceLanguage: String, targetLanguage: String): TranslationFailureReason {
        val offlineLanguage = if (targetLanguage == Languages.ARABIC) sourceLanguage else targetLanguage
        return if (Languages.hasBundledLexicon(offlineLanguage)) {
            TranslationFailureReason.OFFLINE_WORD_NOT_FOUND
        } else {
            TranslationFailureReason.NO_OFFLINE_DICTIONARY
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
            val enrichment = provider.lookup(text, sourceLanguage, targetLanguage) ?: return null
            val sanitized = TranslationSanitizer.sanitize(enrichment.translatedText) ?: return null
            enrichment.copy(translatedText = sanitized)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }
    }
}
