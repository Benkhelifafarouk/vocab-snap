package com.benkhelifafarouk.vocabsnap.data.translation

/**
 * Lexical details shown on the result card. Everything here is optional: a plain
 * machine translation only fills [DictionaryEntry.arabic], while curated dictionary
 * entries and context packs add grammar hints, examples, synonyms and nuance.
 */
enum class PartOfSpeech {
    NOUN,
    VERB,
    ADJECTIVE,
    ADVERB,
    PHRASE,
    PRONOUN,
    PREPOSITION,
    CONJUNCTION,
    INTERJECTION,
    OTHER,
    ;

    companion object {
        fun fromKey(raw: String?): PartOfSpeech =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: OTHER
    }
}

/** Grammar hints for nouns. German nouns carry an [article]; plurals are optional for mass nouns. */
data class NounInfo(
    val article: String? = null,
    val plural: String? = null,
) {
    val hasArticle: Boolean get() = !article.isNullOrBlank()
    val hasPlural: Boolean get() = !plural.isNullOrBlank()
    val isEmpty: Boolean get() = !hasArticle && !hasPlural
}

data class ExampleSentence(
    val source: String,
    val arabic: String,
)

data class DictionaryEntry(
    val source: String,
    val arabic: String,
    val partOfSpeech: PartOfSpeech = PartOfSpeech.OTHER,
    val noun: NounInfo? = null,
    val examples: List<ExampleSentence> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val alternatives: List<String> = emptyList(),
    val nuance: String? = null,
) {
    /** True when the entry adds anything beyond the bare translation. */
    val hasRichContext: Boolean
        get() = noun?.isEmpty == false ||
            examples.isNotEmpty() ||
            synonyms.isNotEmpty() ||
            alternatives.isNotEmpty() ||
            !nuance.isNullOrBlank()

    /** Fills gaps in this entry with data from [other], keeping this entry's own fields. */
    fun mergedWith(other: DictionaryEntry): DictionaryEntry = copy(
        partOfSpeech = if (partOfSpeech == PartOfSpeech.OTHER) other.partOfSpeech else partOfSpeech,
        noun = noun ?: other.noun,
        examples = examples.ifEmpty { other.examples },
        synonyms = synonyms.ifEmpty { other.synonyms },
        alternatives = alternatives.ifEmpty { other.alternatives },
        nuance = nuance ?: other.nuance,
    )
}

internal fun example(source: String, arabic: String): ExampleSentence = ExampleSentence(source, arabic)

internal fun word(
    source: String,
    arabic: String,
    partOfSpeech: PartOfSpeech,
    examples: List<ExampleSentence> = emptyList(),
    synonyms: List<String> = emptyList(),
    alternatives: List<String> = emptyList(),
    nuance: String? = null,
): DictionaryEntry = DictionaryEntry(
    source = source,
    arabic = arabic,
    partOfSpeech = partOfSpeech,
    examples = examples,
    synonyms = synonyms,
    alternatives = alternatives,
    nuance = nuance,
)

internal fun noun(
    source: String,
    arabic: String,
    article: String? = null,
    plural: String? = null,
    examples: List<ExampleSentence> = emptyList(),
    synonyms: List<String> = emptyList(),
    alternatives: List<String> = emptyList(),
    nuance: String? = null,
): DictionaryEntry = DictionaryEntry(
    source = source,
    arabic = arabic,
    partOfSpeech = PartOfSpeech.NOUN,
    noun = NounInfo(article = article, plural = plural),
    examples = examples,
    synonyms = synonyms,
    alternatives = alternatives,
    nuance = nuance,
)

internal fun verb(
    source: String,
    arabic: String,
    examples: List<ExampleSentence> = emptyList(),
    synonyms: List<String> = emptyList(),
    alternatives: List<String> = emptyList(),
    nuance: String? = null,
): DictionaryEntry = word(
    source = source,
    arabic = arabic,
    partOfSpeech = PartOfSpeech.VERB,
    examples = examples,
    synonyms = synonyms,
    alternatives = alternatives,
    nuance = nuance,
)

internal fun adjective(
    source: String,
    arabic: String,
    examples: List<ExampleSentence> = emptyList(),
    synonyms: List<String> = emptyList(),
    alternatives: List<String> = emptyList(),
    nuance: String? = null,
): DictionaryEntry = word(
    source = source,
    arabic = arabic,
    partOfSpeech = PartOfSpeech.ADJECTIVE,
    examples = examples,
    synonyms = synonyms,
    alternatives = alternatives,
    nuance = nuance,
)

internal fun phrase(
    source: String,
    arabic: String,
    examples: List<ExampleSentence> = emptyList(),
    synonyms: List<String> = emptyList(),
    alternatives: List<String> = emptyList(),
    nuance: String? = null,
): DictionaryEntry = word(
    source = source,
    arabic = arabic,
    partOfSpeech = PartOfSpeech.PHRASE,
    examples = examples,
    synonyms = synonyms,
    alternatives = alternatives,
    nuance = nuance,
)
