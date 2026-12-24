package com.benkhelifafarouk.vocabsnap.domain

import java.text.Normalizer
import java.util.Locale

enum class DiffType {
    MATCH,
    MISMATCH,
    MISSING,
    EXTRA,
}

data class DiffPart(
    val expected: Char?,
    val actual: Char?,
    val type: DiffType,
)

data class SpellingResult(
    val correct: Boolean,
    val originalExpected: String,
    val normalizedExpected: String,
    val normalizedActual: String,
    val diff: List<DiffPart>,
)

/**
 * Case-insensitive spelling checker with German-aware normalization.
 *
 * German umlauts and ß are compared through their standard ASCII expansions
 * (ä -> ae, ö -> oe, ü -> ue, ß -> ss), so both "über" and "ueber" are accepted.
 * The diff is an LCS alignment over normalized characters, which highlights missing,
 * extra, and substituted letters one by one.
 */
object SpellingChecker {
    private val whitespace = Regex("\\s+")

    fun normalize(text: String, language: String): String {
        val base = text.replace('\u00A0', ' ').trim().replace(whitespace, " ")
        val preprocessed = if (language == Languages.TURKISH) {
            // Turkish dotted/dotless i must be folded before the locale-independent lowercase.
            base.replace('İ', 'i').replace('I', 'ı')
        } else {
            base
        }
        val cleaned = Normalizer.normalize(preprocessed, Normalizer.Form.NFC).lowercase(Locale.ROOT)
        return when (language) {
            Languages.GERMAN -> buildString {
                for (ch in cleaned) {
                    when (ch) {
                        'ä' -> append("ae")
                        'ö' -> append("oe")
                        'ü' -> append("ue")
                        'ß' -> append("ss")
                        else -> append(ch)
                    }
                }
            }

            Languages.ENGLISH, Languages.FRENCH -> cleaned.replace('’', '\'').replace('‘', '\'')
            else -> cleaned
        }
    }

    fun isCorrect(expected: String, actual: String, language: String): Boolean {
        val normalizedExpected = normalize(expected, language)
        val normalizedActual = normalize(actual, language)
        return normalizedExpected.isNotEmpty() && normalizedExpected == normalizedActual
    }

    fun check(expected: String, actual: String, language: String): SpellingResult {
        val normalizedExpected = normalize(expected, language)
        val normalizedActual = normalize(actual, language)
        val isCorrect = normalizedExpected.isNotEmpty() && normalizedExpected == normalizedActual
        return SpellingResult(
            correct = isCorrect,
            originalExpected = expected,
            normalizedExpected = normalizedExpected,
            normalizedActual = normalizedActual,
            diff = diff(normalizedExpected, normalizedActual),
        )
    }

    private fun diff(expected: String, actual: String): List<DiffPart> {
        val m = expected.length
        val n = actual.length
        if (m == 0 && n == 0) return emptyList()

        // lcs[i][j] = LCS length of expected[0..i) and actual[0..j)
        val lcs = Array(m + 1) { IntArray(n + 1) }
        for (i in 1..m) {
            for (j in 1..n) {
                lcs[i][j] = if (expected[i - 1] == actual[j - 1]) {
                    lcs[i - 1][j - 1] + 1
                } else {
                    maxOf(lcs[i - 1][j], lcs[i][j - 1])
                }
            }
        }

        val reversed = ArrayList<DiffPart>(maxOf(m, n))
        var i = m
        var j = n
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && expected[i - 1] == actual[j - 1] -> {
                    reversed += DiffPart(expected[i - 1], actual[j - 1], DiffType.MATCH)
                    i--
                    j--
                }

                // A substitution keeps the same LCS length: pair the two letters as a mismatch
                // so "Haus" vs "Hous" highlights a/o instead of a missing letter plus an extra one.
                i > 0 && j > 0 && lcs[i][j] == lcs[i - 1][j - 1] -> {
                    reversed += DiffPart(expected[i - 1], actual[j - 1], DiffType.MISMATCH)
                    i--
                    j--
                }

                i > 0 && (j == 0 || lcs[i - 1][j] >= lcs[i][j - 1]) -> {
                    reversed += DiffPart(expected[i - 1], null, DiffType.MISSING)
                    i--
                }

                else -> {
                    reversed += DiffPart(null, actual[j - 1], DiffType.EXTRA)
                    j--
                }
            }
        }
        return reversed.asReversed()
    }
}
