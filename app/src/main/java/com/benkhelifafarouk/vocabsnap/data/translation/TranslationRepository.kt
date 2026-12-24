package com.benkhelifafarouk.vocabsnap.data.translation

/**
 * Where a result came from. Shown as a badge on the result card so the app never
 * pretends that a machine translation is as rich as a curated dictionary entry.
 */
enum class TranslationProvider {
    /** Bundled curated lexicon: translation + grammar hints, examples, synonyms, nuance. */
    OFFLINE_DICTIONARY,

    /** Bundled (or pluggable remote) context pack: topical words with examples and nuance. */
    CONTEXT_PACK,

    /** ML Kit on-device translation: translation only, no rich context. */
    ML_KIT_ON_DEVICE,
}

enum class TranslationFailureReason {
    EMPTY_INPUT,
    UNSUPPORTED_LANGUAGE,

    /** The pair is supported, but the source (or reverse target) has no bundled lexicon. */
    NO_OFFLINE_DICTIONARY,
    OFFLINE_WORD_NOT_FOUND,
    MODEL_UNAVAILABLE,
    UNKNOWN,
}

sealed interface TranslationResult {
    data class Success(
        val provider: TranslationProvider,
        val entry: DictionaryEntry,
    ) : TranslationResult {
        val translatedText: String get() = entry.arabic
    }

    data class Unavailable(
        val reason: TranslationFailureReason,
    ) : TranslationResult
}

/** Rich context returned by a [ContextProvider] for one word or phrase. */
data class ContextEnrichment(
    val translatedText: String,
    val partOfSpeech: PartOfSpeech = PartOfSpeech.OTHER,
    val noun: NounInfo? = null,
    val examples: List<ExampleSentence> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val alternatives: List<String> = emptyList(),
    val nuance: String? = null,
) {
    fun toEntry(source: String): DictionaryEntry = DictionaryEntry(
        source = source,
        arabic = translatedText,
        partOfSpeech = partOfSpeech,
        noun = noun,
        examples = examples,
        synonyms = synonyms,
        alternatives = alternatives,
        nuance = nuance,
    )
}

/**
 * Optional pluggable context source: bundled context packs in v0.2.0, a remote API
 * later. Returning null or throwing simply lets the repository fall through to the
 * next source, so a missing provider never breaks translation.
 */
interface ContextProvider {
    suspend fun lookup(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): ContextEnrichment?
}

/**
 * Pluggable translation boundary. Swap in a remote API later without touching the UI
 * or history code.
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
