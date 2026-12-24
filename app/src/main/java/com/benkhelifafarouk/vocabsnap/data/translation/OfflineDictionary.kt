package com.benkhelifafarouk.vocabsnap.data.translation

import com.benkhelifafarouk.vocabsnap.data.translation.lexicon.EnglishLexicon
import com.benkhelifafarouk.vocabsnap.data.translation.lexicon.GermanLexicon
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer

/**
 * Bundled offline lexicon for common German/English words and phrases. It is the first
 * translation source, so the core experience works with no network. Entries live in
 * [GermanLexicon] and [EnglishLexicon]; unknown words fall through to bundled context
 * packs and then to the optional ML Kit on-device translator.
 */
object OfflineDictionary {
    private val entriesByLanguage: Map<String, Map<String, DictionaryEntry>> = mapOf(
        Languages.GERMAN to GermanLexicon.entries.associateBy { TextNormalizer.lookupKey(it.source) },
        Languages.ENGLISH to EnglishLexicon.entries.associateBy { TextNormalizer.lookupKey(it.source) },
    )

    /** Full entry (translation + grammar hints, examples, synonyms, nuance) or null. */
    fun entry(text: String, sourceLanguage: String): DictionaryEntry? {
        val key = TextNormalizer.lookupKey(text)
        if (key.isEmpty()) return null
        return entriesByLanguage[sourceLanguage]?.get(key)
    }

    fun lookup(text: String, sourceLanguage: String): String? = entry(text, sourceLanguage)?.arabic

    /** Distinct Arabic translations used as fallback distractors in the quiz. */
    fun translationsFor(sourceLanguage: String): List<String> =
        entriesByLanguage[sourceLanguage]?.values?.map { it.arabic }?.distinct().orEmpty()

    fun size(sourceLanguage: String): Int = entriesByLanguage[sourceLanguage]?.size ?: 0

    /** All curated entries for a language (used by tests and diagnostics). */
    fun allEntries(sourceLanguage: String): List<DictionaryEntry> =
        entriesByLanguage[sourceLanguage]?.values?.toList().orEmpty()
}
