package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.domain.Languages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagesTest {

    @Test
    fun foreignLanguagesCoverGermanEnglishFrenchSpanishItalianTurkish() {
        assertEquals(
            listOf("de", "en", "fr", "es", "it", "tr"),
            Languages.foreignLanguages,
        )
        assertEquals(listOf("de", "en", "fr", "es", "it", "tr", "ar"), Languages.sourceOptions)
        assertEquals("de", Languages.DEFAULT_SOURCE)
        assertEquals("ar", Languages.TARGET)
        assertEquals(listOf("en", "de", "ar"), Languages.uiOptions)
    }

    @Test
    fun supportedPairsAreForeignToArabicAndArabicToForeignOnly() {
        Languages.foreignLanguages.forEach { foreign ->
            assertTrue("$foreign -> ar should be supported", Languages.isSupportedPair(foreign, "ar"))
            assertTrue("ar -> $foreign should be supported", Languages.isSupportedPair("ar", foreign))
            assertFalse("$foreign -> $foreign should be rejected", Languages.isSupportedPair(foreign, foreign))
        }
        // Foreign -> foreign pairs are not part of the learning model.
        assertFalse(Languages.isSupportedPair("de", "en"))
        assertFalse(Languages.isSupportedPair("fr", "es"))
        assertFalse(Languages.isSupportedPair("ar", "ar"))
        assertFalse(Languages.isSupportedPair("xx", "ar"))
        assertFalse(Languages.isSupportedPair("ar", "xx"))
        assertFalse(Languages.isSupportedPair("", "ar"))
    }

    @Test
    fun onlyGermanAndEnglishShipABundledLexicon() {
        assertTrue(Languages.hasBundledLexicon("de"))
        assertTrue(Languages.hasBundledLexicon("en"))
        listOf("fr", "es", "it", "tr", "ar").forEach { language ->
            assertFalse("$language should rely on the on-device pack", Languages.hasBundledLexicon(language))
        }
        assertTrue(Languages.isSupportedSource("ar"))
        assertTrue(Languages.isSupportedSource("tr"))
        assertFalse(Languages.isSupportedSource("ja"))
        assertTrue(Languages.isSupportedTarget("ar"))
        assertTrue(Languages.isSupportedTarget("it"))
        assertFalse(Languages.isSupportedTarget("ja"))
    }

    @Test
    fun shortCodesAreUppercaseTwoLetterBadges() {
        assertEquals("DE", Languages.shortCode("de"))
        assertEquals("EN", Languages.shortCode("en"))
        assertEquals("FR", Languages.shortCode("fr"))
        assertEquals("ES", Languages.shortCode("es"))
        assertEquals("IT", Languages.shortCode("it"))
        assertEquals("TR", Languages.shortCode("tr"))
        assertEquals("AR", Languages.shortCode("ar"))
    }

    @Test
    fun specialCharactersKeepGermanKeysAndAddLanguageSpecificDiacritics() {
        assertEquals(listOf('ä', 'ö', 'ü', 'ß'), Languages.specialCharacters("de"))
        assertTrue(Languages.specialCharacters("fr").containsAll(listOf('é', 'è', 'ê', 'ç', 'œ')))
        assertTrue(Languages.specialCharacters("es").containsAll(listOf('ñ', 'á', 'é', 'í', 'ó', 'ú', 'ü', '¿', '¡')))
        assertTrue(Languages.specialCharacters("it").containsAll(listOf('à', 'è', 'é', 'ì', 'ò', 'ù')))
        assertTrue(Languages.specialCharacters("tr").containsAll(listOf('ç', 'ğ', 'ı', 'İ', 'ö', 'ş', 'ü')))
        assertTrue(Languages.specialCharacters("en").isEmpty())
        assertTrue(Languages.specialCharacters("ar").isEmpty())
        assertTrue(Languages.specialCharacters("xx").isEmpty())
        // German keys must not leak into other languages.
        assertFalse(Languages.specialCharacters("fr").contains('ß'))
        assertFalse(Languages.specialCharacters("tr").contains('ß'))
    }

    @Test
    fun uiLanguageHelpersStayLimitedToEnglishGermanArabic() {
        assertEquals("en", Languages.normalizeUiLanguage(null))
        assertEquals("en", Languages.normalizeUiLanguage("fr"))
        assertEquals("de", Languages.normalizeUiLanguage("de"))
        assertEquals("ar", Languages.normalizeUiLanguage("ar"))
        assertTrue(Languages.isSupportedUiLanguage("en"))
        assertFalse(Languages.isSupportedUiLanguage("tr"))
    }
}
