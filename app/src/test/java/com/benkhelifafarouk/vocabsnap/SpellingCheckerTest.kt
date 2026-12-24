package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.domain.DiffType
import com.benkhelifafarouk.vocabsnap.domain.SpellingChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellingCheckerTest {

    @Test
    fun normalize_appliesGermanCharacterExpansions() {
        assertEquals("aeoeuess", SpellingChecker.normalize("ÄÖÜß", "de"))
        assertEquals("strasse", SpellingChecker.normalize("Straße", "de"))
        assertEquals("ueber", SpellingChecker.normalize("über", "de"))
        assertEquals("gross", SpellingChecker.normalize("GROSS", "de"))
        // German-specific expansions do not apply to English.
        assertEquals("über", SpellingChecker.normalize("über", "en"))
    }

    @Test
    fun check_acceptsGermanUmlautTransliterations() {
        assertTrue(SpellingChecker.isCorrect("über", "ueber", "de"))
        assertTrue(SpellingChecker.isCorrect("Über", "ueber", "de"))
        assertTrue(SpellingChecker.isCorrect("Straße", "Strasse", "de"))
        assertTrue(SpellingChecker.isCorrect("STRASSE", "straße", "de"))
        assertTrue(SpellingChecker.isCorrect("Äpfel", "Aepfel", "de"))
        assertTrue(SpellingChecker.isCorrect("Gießen", "giessen", "de"))
        assertTrue(SpellingChecker.isCorrect("Öl", "Oel", "de"))
        assertTrue(SpellingChecker.isCorrect("Müde", "muede", "de"))
    }

    @Test
    fun check_requiresUmlautExpansionForGerman() {
        assertFalse(SpellingChecker.isCorrect("über", "uber", "de"))
        assertFalse(SpellingChecker.isCorrect("Straße", "strase", "de"))
        // English words keep their accents and are not transliterated.
        assertFalse(SpellingChecker.isCorrect("über", "ueber", "en"))
    }

    @Test
    fun check_isCaseAndWhitespaceInsensitive() {
        assertTrue(SpellingChecker.isCorrect("Guten Morgen", "  guten   MORGEN ", "de"))
        assertTrue(SpellingChecker.isCorrect("Thank you", "thank   you", "en"))
    }

    @Test
    fun check_normalizesUnicodeAndEnglishApostrophes() {
        // NFD (u + combining diaeresis) must match NFC "ü".
        assertTrue(SpellingChecker.isCorrect("über", "u\u0308ber", "de"))
        assertTrue(SpellingChecker.isCorrect("don't", "don’t", "en"))
        assertFalse(SpellingChecker.isCorrect("don't", "dont", "en"))
    }

    @Test
    fun check_rejectsEmptyOrBlankAnswers() {
        assertFalse(SpellingChecker.isCorrect("Hund", "", "de"))
        assertFalse(SpellingChecker.isCorrect("Hund", "   ", "de"))
        val result = SpellingChecker.check("Hund", "", "de")
        assertFalse(result.correct)
        assertEquals(4, result.diff.count { it.type == DiffType.MISSING })
    }

    @Test
    fun diff_highlightsMissingTransliteratedLetter() {
        val result = SpellingChecker.check("über", "uber", "de")
        assertFalse(result.correct)
        assertEquals("ueber", result.normalizedExpected)
        assertEquals("uber", result.normalizedActual)
        assertEquals(listOf('e'), result.diff.filter { it.type == DiffType.MISSING }.map { it.expected })
        assertTrue(result.diff.none { it.type == DiffType.EXTRA || it.type == DiffType.MISMATCH })
    }

    @Test
    fun diff_highlightsExtraLetter() {
        val result = SpellingChecker.check("ueber", "uebber", "de")
        assertFalse(result.correct)
        val extras = result.diff.filter { it.type == DiffType.EXTRA }
        assertEquals(1, extras.size)
        assertEquals('b', extras.single().actual)
        assertEquals(null, extras.single().expected)
    }

    @Test
    fun diff_highlightsSubstitutedLetter() {
        val result = SpellingChecker.check("Haus", "Hous", "de")
        assertFalse(result.correct)
        val mismatches = result.diff.filter { it.type == DiffType.MISMATCH }
        assertEquals(1, mismatches.size)
        assertEquals('a', mismatches.single().expected)
        assertEquals('o', mismatches.single().actual)
    }

    @Test
    fun diff_handlesInsertionsAndDeletionsTogether() {
        val result = SpellingChecker.check("Buch", "Bch", "de")
        assertFalse(result.correct)
        assertEquals(1, result.diff.count { it.type == DiffType.MISSING && it.expected == 'u' })
    }

    @Test
    fun correctAnswer_hasOnlyMatchParts() {
        val result = SpellingChecker.check("Straße", "STRASSE", "de")
        assertTrue(result.correct)
        assertEquals("strasse", result.normalizedExpected)
        assertTrue(result.diff.isNotEmpty())
        assertTrue(result.diff.all { it.type == DiffType.MATCH })
        assertEquals(result.normalizedExpected.length, result.diff.size)
    }
}
