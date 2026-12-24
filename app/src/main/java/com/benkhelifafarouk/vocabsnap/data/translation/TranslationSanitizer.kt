package com.benkhelifafarouk.vocabsnap.data.translation

/**
 * Cleans machine/context translations before they reach the UI or history.
 *
 * ML Kit (and remote providers) can return surrounding whitespace, line breaks, tabs,
 * zero-width characters or bidi control marks. Those are removed/collapsed so the
 * result is a single clean line; a response that is blank after cleaning is treated
 * as "no translation" so the repository can report a clear failure instead of saving
 * an empty word.
 */
object TranslationSanitizer {
    private val whitespace = Regex("\\s+")

    fun sanitize(raw: String?): String? {
        if (raw == null) return null
        val builder = StringBuilder(raw.length)
        for (ch in raw) {
            when {
                ch == '\u200B' || ch == '\u200E' || ch == '\u200F' || ch == '\u2060' || ch == '\uFEFF' -> Unit
                ch in '\u202A'..'\u202E' || ch in '\u2066'..'\u2069' -> Unit
                ch.isISOControl() || ch == '\u00A0' -> builder.append(' ')
                else -> builder.append(ch)
            }
        }
        return builder.toString().replace(whitespace, " ").trim().ifEmpty { null }
    }
}
