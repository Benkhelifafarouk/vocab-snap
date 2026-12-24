package com.benkhelifafarouk.vocabsnap.data.translation

import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer

/** A parsed context pack: a topical set of entries with examples for one source language. */
data class ContextPack(
    val id: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val entries: List<DictionaryEntry>,
)

/**
 * Parser for the plain-text context pack format used by the bundled assets in
 * the `assets/context_packs` folder and by any future remote/context provider.
 *
 * ```
 * # comments start with '#'
 * pack: de-study
 * language: de
 * target: ar
 *
 * entry: Aufzug
 * translation: مصعد
 * pos: noun
 * article: der
 * plural: die Aufzüge
 * example: Der Aufzug ist kaputt. | المصعد معطل.
 * synonym: Lift
 * alt: مصعد كهربائي
 * nuance: Short usage note.
 * ```
 *
 * Rules:
 * - `entry:` starts a new entry; `translation:` is required for the entry to be kept.
 * - `example:` needs both sides separated by `|`; malformed examples are skipped.
 * - `synonym:` / `alt:` accept several values separated by `;`.
 * - unknown keys and lines outside an entry are ignored, so packs stay forward-compatible.
 */
object ContextPackParser {
    private const val NONE_MARKER = "-"

    fun parse(text: String, fallbackId: String = "pack"): ContextPack? {
        var packId = fallbackId
        var language: String? = null
        var target = Languages.ARABIC

        val entries = mutableListOf<DictionaryEntry>()
        var source: String? = null
        var translation: String? = null
        var partOfSpeech: PartOfSpeech? = null
        var article: String? = null
        var plural: String? = null
        var nuance: String? = null
        val examples = mutableListOf<ExampleSentence>()
        val synonyms = mutableListOf<String>()
        val alternatives = mutableListOf<String>()

        fun resetEntry() {
            source = null
            translation = null
            partOfSpeech = null
            article = null
            plural = null
            nuance = null
            examples.clear()
            synonyms.clear()
            alternatives.clear()
        }

        fun flushEntry() {
            val word = source?.trim().orEmpty()
            val arabic = translation?.trim().orEmpty()
            if (word.isNotEmpty() && arabic.isNotEmpty()) {
                val resolvedPos = partOfSpeech ?: if (article != null || plural != null) PartOfSpeech.NOUN else PartOfSpeech.OTHER
                val nounInfo = if (resolvedPos == PartOfSpeech.NOUN && (article != null || plural != null)) {
                    NounInfo(article = article, plural = plural)
                } else {
                    null
                }
                entries += DictionaryEntry(
                    source = word,
                    arabic = arabic,
                    partOfSpeech = resolvedPos,
                    noun = nounInfo,
                    examples = examples.toList(),
                    synonyms = synonyms.toList(),
                    alternatives = alternatives.toList(),
                    nuance = nuance,
                )
            }
            resetEntry()
        }

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) return@forEach
            val colon = line.indexOf(':')
            if (colon <= 0) return@forEach
            val key = line.substring(0, colon).trim().lowercase()
            val value = line.substring(colon + 1).trim()
            if (value.isEmpty()) return@forEach

            if (source == null) {
                when (key) {
                    "pack", "id" -> packId = value
                    "language", "source" -> language = value.lowercase()
                    "target" -> target = value.lowercase()
                    "entry", "word" -> source = value
                    else -> Unit
                }
                return@forEach
            }

            when (key) {
                "entry", "word" -> {
                    flushEntry()
                    source = value
                }

                "translation", "arabic" -> translation = value
                "pos" -> partOfSpeech = PartOfSpeech.fromKey(value)
                "article" -> article = value.lowercase().takeUnless { it == NONE_MARKER }
                "plural" -> plural = value.takeUnless { it == NONE_MARKER || it == "—" }
                "nuance", "note" -> nuance = value
                "example" -> parseExample(value)?.let { examples += it }
                "synonym", "synonyms" -> synonyms += splitList(value)
                "alt", "alternative", "alternatives" -> alternatives += splitList(value)
                else -> Unit
            }
        }
        flushEntry()

        val resolvedLanguage = language?.takeIf { Languages.isSupportedSource(it) } ?: return null
        return ContextPack(
            id = packId,
            sourceLanguage = resolvedLanguage,
            targetLanguage = target,
            entries = entries,
        )
    }

    private fun parseExample(value: String): ExampleSentence? {
        val separator = value.indexOf('|')
        if (separator <= 0) return null
        val source = value.substring(0, separator).trim()
        val arabic = value.substring(separator + 1).trim()
        if (source.isEmpty() || arabic.isEmpty()) return null
        return ExampleSentence(source = source, arabic = arabic)
    }

    private fun splitList(value: String): List<String> =
        value.split(';').map { it.trim() }.filter { it.isNotEmpty() }
}

/**
 * In-memory [ContextProvider] backed by parsed context packs. Bundled packs are loaded
 * from `assets/context_packs`; a remote provider can implement [ContextProvider] with
 * the same contract.
 */
class TextContextPackProvider(packs: List<ContextPack>) : ContextProvider {
    private val byLanguage: Map<String, Map<String, DictionaryEntry>> = packs
        .filter { it.targetLanguage == Languages.ARABIC }
        .flatMap { it.entries.map { entry -> it.sourceLanguage to entry } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, entries) -> entries.associateBy { TextNormalizer.lookupKey(it.source) } }

    /** Reverse index for Arabic -> foreign lookups: target language -> (Arabic key -> reversed entry). */
    private val reverseByLanguage: Map<String, Map<String, DictionaryEntry>> = packs
        .filter { it.targetLanguage == Languages.ARABIC }
        .flatMap { pack -> pack.entries.map { entry -> pack.sourceLanguage to entry } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, entries) ->
            val reverse = LinkedHashMap<String, DictionaryEntry>()
            entries.forEach { entry ->
                val key = TextNormalizer.lookupKey(entry.arabic)
                if (key.isNotEmpty() && key !in reverse) {
                    reverse[key] = DictionaryEntry(
                        source = entry.arabic,
                        arabic = entry.source,
                        partOfSpeech = entry.partOfSpeech,
                        noun = entry.noun,
                        examples = entry.examples.map { ExampleSentence(source = it.arabic, arabic = it.source) },
                        synonyms = entry.synonyms,
                        alternatives = emptyList(),
                        nuance = entry.nuance,
                    )
                }
            }
            reverse
        }

    override suspend fun lookup(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): ContextEnrichment? {
        val key = TextNormalizer.lookupKey(text)
        if (key.isEmpty()) return null
        if (targetLanguage == Languages.ARABIC) {
            val entry = byLanguage[sourceLanguage]?.get(key) ?: return null
            return entry.toEnrichment()
        }
        if (sourceLanguage == Languages.ARABIC) {
            val entry = reverseByLanguage[targetLanguage]?.get(key) ?: return null
            return entry.toEnrichment()
        }
        return null
    }

    fun size(sourceLanguage: String): Int = byLanguage[sourceLanguage]?.size ?: 0

    companion object {
        /** Parses raw pack texts (name to content); invalid packs are ignored. */
        fun fromRawPacks(rawPacks: List<Pair<String, String>>): TextContextPackProvider =
            TextContextPackProvider(rawPacks.mapNotNull { (name, content) -> ContextPackParser.parse(content, name) })
    }
}

internal fun DictionaryEntry.toEnrichment(): ContextEnrichment = ContextEnrichment(
    translatedText = arabic,
    partOfSpeech = partOfSpeech,
    noun = noun,
    examples = examples,
    synonyms = synonyms,
    alternatives = alternatives,
    nuance = nuance,
)
