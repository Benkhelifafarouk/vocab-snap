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
 *
 * The same lexicons are indexed backwards (Arabic translation -> German/English word)
 * so the optional Arabic -> foreign swap mode works offline too. French, Spanish,
 * Italian and Turkish have no bundled lexicon and rely on the on-device ML Kit pack.
 */
object OfflineDictionary {
    private val entriesByLanguage: Map<String, Map<String, DictionaryEntry>> = mapOf(
        Languages.GERMAN to GermanLexicon.entries.associateBy { TextNormalizer.lookupKey(it.source) },
        Languages.ENGLISH to EnglishLexicon.entries.associateBy { TextNormalizer.lookupKey(it.source) },
    )

    /** Reverse index: target language -> (normalized Arabic translation -> reversed entry). */
    private val reverseByLanguage: Map<String, Map<String, DictionaryEntry>> by lazy {
        entriesByLanguage.mapValues { (_, entries) ->
            val reverse = LinkedHashMap<String, DictionaryEntry>()
            entries.values.forEach { entry ->
                val key = TextNormalizer.lookupKey(entry.arabic)
                if (key.isNotEmpty() && key !in reverse) {
                    reverse[key] = entry.reversed(entry.arabic)
                }
            }
            reverse
        }
    }

    /** Full entry (translation + grammar hints, examples, synonyms, nuance) or null. */
    fun entry(text: String, sourceLanguage: String): DictionaryEntry? {
        val key = TextNormalizer.lookupKey(text)
        if (key.isEmpty()) return null
        return entriesByLanguage[sourceLanguage]?.get(key)
    }

    fun lookup(text: String, sourceLanguage: String): String? = entry(text, sourceLanguage)?.arabic

    /**
     * Arabic -> German/English lookup built from the same curated entries. The returned
     * entry has `source` = the Arabic input and `arabic` = the foreign word (the field is
     * the generic "translated text" slot); examples are swapped accordingly.
     */
    fun reverseEntry(arabicText: String, targetLanguage: String): DictionaryEntry? {
        val key = TextNormalizer.lookupKey(arabicText)
        if (key.isEmpty()) return null
        return reverseByLanguage[targetLanguage]?.get(key)
    }

    /** Distinct Arabic translations used as fallback distractors in the quiz. */
    fun translationsFor(sourceLanguage: String): List<String> =
        entriesByLanguage[sourceLanguage]?.values?.map { it.arabic }?.distinct().orEmpty()

    fun size(sourceLanguage: String): Int = entriesByLanguage[sourceLanguage]?.size ?: 0

    /** All curated entries for a language (used by tests and diagnostics). */
    fun allEntries(sourceLanguage: String): List<DictionaryEntry> =
        entriesByLanguage[sourceLanguage]?.values?.toList().orEmpty()

    private fun DictionaryEntry.reversed(arabicSource: String): DictionaryEntry = DictionaryEntry(
        source = arabicSource,
        arabic = source,
        partOfSpeech = partOfSpeech,
        noun = noun,
        examples = examples.map { ExampleSentence(source = it.arabic, arabic = it.source) },
        synonyms = synonyms,
        alternatives = emptyList(),
        nuance = nuance,
    )
}
