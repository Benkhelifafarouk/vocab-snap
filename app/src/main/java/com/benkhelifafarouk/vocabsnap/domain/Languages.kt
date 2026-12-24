package com.benkhelifafarouk.vocabsnap.domain

import java.util.Locale

/**
 * Language codes used by the translator, TTS layer, dictionary, and history.
 *
 * The learning model is foreign word -> Arabic meaning, with Arabic as the default
 * target. German, English, French, Spanish, Italian and Turkish are selectable as
 * sources; the swap button can additionally flip Arabic -> foreign ("reverse mode")
 * where the pair is supported. The app UI itself ships in English, German and Arabic.
 */
object Languages {
    const val GERMAN = "de"
    const val ENGLISH = "en"
    const val FRENCH = "fr"
    const val SPANISH = "es"
    const val ITALIAN = "it"
    const val TURKISH = "tr"
    const val ARABIC = "ar"

    const val DEFAULT_SOURCE = GERMAN
    const val TARGET = ARABIC

    /** Foreign languages with a bundled offline lexicon (and context packs). */
    val bundledLexiconLanguages: List<String> = listOf(GERMAN, ENGLISH)

    /** Every foreign language selectable as a source (and as target in reverse mode). */
    val foreignLanguages: List<String> = listOf(GERMAN, ENGLISH, FRENCH, SPANISH, ITALIAN, TURKISH)

    /** All languages offered in the source selector: foreign languages plus Arabic. */
    val sourceOptions: List<String> = foreignLanguages + ARABIC

    val uiOptions: List<String> = listOf(ENGLISH, GERMAN, ARABIC)

    fun isForeign(language: String): Boolean = language in foreignLanguages

    fun isSupportedSource(language: String): Boolean = language in foreignLanguages || language == ARABIC

    fun isSupportedTarget(language: String): Boolean = language == ARABIC || language in foreignLanguages

    /**
     * Supported pairs:
     * - foreign -> Arabic (the default learning direction),
     * - Arabic -> foreign (optional swap/reverse mode).
     * Same-language pairs and foreign -> foreign pairs are rejected.
     */
    fun isSupportedPair(sourceLanguage: String, targetLanguage: String): Boolean {
        if (sourceLanguage == targetLanguage) return false
        return (targetLanguage == ARABIC && isForeign(sourceLanguage)) ||
            (sourceLanguage == ARABIC && isForeign(targetLanguage))
    }

    fun hasBundledLexicon(language: String): Boolean = language in bundledLexiconLanguages

    /** Short uppercase badge label used in history and menus: DE, EN, FR, ES, IT, TR, AR. */
    fun shortCode(language: String): String = language.uppercase(Locale.ROOT).take(2)

    /**
     * Extra characters offered above the spelling keyboard for a source language.
     * German keeps the classic umlauts + ß; other languages get their own diacritics.
     */
    fun specialCharacters(language: String): List<Char> = when (language) {
        GERMAN -> listOf('ä', 'ö', 'ü', 'ß')
        FRENCH -> listOf('à', 'â', 'ç', 'é', 'è', 'ê', 'ë', 'î', 'ï', 'ô', 'ù', 'û', 'ü', 'ÿ', 'œ')
        SPANISH -> listOf('á', 'é', 'í', 'ó', 'ú', 'ü', 'ñ', '¿', '¡')
        ITALIAN -> listOf('à', 'è', 'é', 'ì', 'ò', 'ù')
        TURKISH -> listOf('ç', 'ğ', 'ı', 'İ', 'ö', 'ş', 'ü')
        else -> emptyList()
    }

    fun isSupportedUiLanguage(language: String): Boolean = language in uiOptions
    fun normalizeUiLanguage(language: String?): String =
        if (language != null && language in uiOptions) language else ENGLISH
}
