package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.translation.TranslationSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TranslationSanitizerTest {

    @Test
    fun nullAndBlankInputsBecomeNull() {
        assertNull(TranslationSanitizer.sanitize(null))
        assertNull(TranslationSanitizer.sanitize(""))
        assertNull(TranslationSanitizer.sanitize("   \t\n  "))
        assertNull(TranslationSanitizer.sanitize("\u00A0\u200B\uFEFF"))
    }

    @Test
    fun collapsesWhitespaceAndNewlinesToASingleCleanLine() {
        assertEquals("مرحبًا بالعالم", TranslationSanitizer.sanitize("  مرحبًا \n\n  بالعالم \t "))
        assertEquals("bonjour le monde", TranslationSanitizer.sanitize("bonjour\u00A0\r\nle   monde"))
        assertEquals("Guten Morgen", TranslationSanitizer.sanitize("Guten\u0000Morgen"))
    }

    @Test
    fun stripsZeroWidthAndBidiControlCharacters() {
        assertEquals("abc", TranslationSanitizer.sanitize("a\u200Bb\u200Ec\u200F"))
        assertEquals("مرحبا", TranslationSanitizer.sanitize("\uFEFF\u202Aمرحبا\u202C\u2066"))
        assertEquals("hello world", TranslationSanitizer.sanitize("\u2060hello\u2069 world"))
    }

    @Test
    fun preservesLettersDigitsAndPunctuationAcrossLanguages() {
        assertEquals("Ça va ? Très bien !", TranslationSanitizer.sanitize(" Ça va ?  Très bien ! "))
        assertEquals("¿Dónde está el niño?", TranslationSanitizer.sanitize("¿Dónde está el niño?"))
        assertEquals("İstanbul’da güzel bir gün.", TranslationSanitizer.sanitize("İstanbul’da güzel bir gün."))
        assertEquals("شكرًا جزيلًا!", TranslationSanitizer.sanitize("شكرًا جزيلًا!"))
    }
}
