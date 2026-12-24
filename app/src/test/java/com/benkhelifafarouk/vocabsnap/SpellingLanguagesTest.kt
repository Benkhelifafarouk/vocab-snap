package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.SpellingChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.3.0: spelling normalization for the expanded source languages. */
class SpellingLanguagesTest {

    @Test
    fun germanRulesAreUnchanged() {
        assertEquals("aeoeuess", SpellingChecker.normalize("ÄÖÜß", Languages.GERMAN))
        assertTrue(SpellingChecker.isCorrect("Straße", "Strasse", "de"))
        assertFalse(SpellingChecker.isCorrect("Straße", "Strasse", "fr"))
    }

    @Test
    fun frenchAcceptsTypographicApostrophesButKeepsAccents() {
        assertTrue(SpellingChecker.isCorrect("l’école", "l'école", "fr"))
        assertTrue(SpellingChecker.isCorrect("Français", "français", "fr"))
        assertFalse("accents matter in French", SpellingChecker.isCorrect("français", "francais", "fr"))
        assertEquals("cœur", SpellingChecker.normalize("CŒUR", "fr"))
    }

    @Test
    fun spanishAndItalianKeepTheirDiacritics() {
        assertTrue(SpellingChecker.isCorrect("niño", "NIÑO", "es"))
        assertFalse(SpellingChecker.isCorrect("niño", "nino", "es"))
        assertTrue(SpellingChecker.isCorrect("perché", "PERCHÉ", "it"))
        assertFalse(SpellingChecker.isCorrect("perché", "perche", "it"))
    }

    @Test
    fun turkishFoldsDottedAndDotlessICorrectly() {
        assertTrue(SpellingChecker.isCorrect("İstanbul", "istanbul", "tr"))
        assertTrue(SpellingChecker.isCorrect("Işık", "ışık", "tr"))
        assertFalse("dotted and dotless i are different letters in Turkish", SpellingChecker.isCorrect("ışık", "isik", "tr"))
        assertTrue(SpellingChecker.isCorrect("Güneş", "güneş", "tr"))
        assertEquals("istanbul", SpellingChecker.normalize("İSTANBUL", "tr"))
        assertEquals("ışık", SpellingChecker.normalize("IŞIK", "tr"))
    }
}
