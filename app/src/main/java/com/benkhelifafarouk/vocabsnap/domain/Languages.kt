package com.benkhelifafarouk.vocabsnap.domain

/**
 * Language codes used by the translator, TTS layer, dictionary, and history.
 * Phase 1 supports German/English -> Arabic, and an app UI in English/German/Arabic.
 */
object Languages {
    const val GERMAN = "de"
    const val ENGLISH = "en"
    const val ARABIC = "ar"

    const val DEFAULT_SOURCE = GERMAN
    const val TARGET = ARABIC

    val sourceOptions: List<String> = listOf(GERMAN, ENGLISH)
    val uiOptions: List<String> = listOf(ENGLISH, GERMAN, ARABIC)

    fun isSupportedSource(language: String): Boolean = language == GERMAN || language == ENGLISH
    fun isSupportedUiLanguage(language: String): Boolean = language in uiOptions
    fun normalizeUiLanguage(language: String?): String =
        if (language != null && language in uiOptions) language else ENGLISH
}
