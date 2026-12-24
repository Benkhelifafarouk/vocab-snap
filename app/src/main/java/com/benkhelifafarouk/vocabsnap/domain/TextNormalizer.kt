package com.benkhelifafarouk.vocabsnap.domain

import java.util.Locale

/**
 * Normalizes user-entered words for dictionary lookup and history de-duplication.
 * Display text keeps the user's casing, while keys are lowercase and whitespace-stable.
 */
object TextNormalizer {
    private val whitespace = Regex("\\s+")
    private val surroundingPunctuation = charArrayOf(
        '.', '!', '?', ',', ';', ':', '،', '؟', '"', '«', '»', '“', '”',
    )

    fun cleanQuery(raw: String): String {
        val collapsed = raw.trim().replace(whitespace, " ")
        return collapsed.trim(*surroundingPunctuation).replace(whitespace, " ").trim()
    }

    fun wordKey(raw: String): String =
        cleanQuery(raw).lowercase(Locale.ROOT).replace('’', '\'')

    fun lookupKey(raw: String): String = wordKey(raw)
}
