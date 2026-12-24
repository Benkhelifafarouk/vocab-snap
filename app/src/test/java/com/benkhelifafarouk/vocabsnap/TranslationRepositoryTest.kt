package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.translation.DefaultTranslationRepository
import com.benkhelifafarouk.vocabsnap.data.translation.MachineTranslationFallback
import com.benkhelifafarouk.vocabsnap.data.translation.OfflineDictionary
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationFailureReason
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationProvider
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationRepositoryTest {

    private class RecordingFallback(
        private val translated: String? = null,
        private val failure: Throwable? = null,
    ) : MachineTranslationFallback {
        var calls: Int = 0
            private set
        var lastText: String? = null
            private set

        override suspend fun translate(text: String, sourceLanguage: String, targetLanguage: String): String? {
            calls++
            lastText = text
            failure?.let { throw it }
            return translated
        }
    }

    @Test
    fun bundledDictionaryHit_isReturnedWithoutCallingFallback() = runTest {
        val fallback = RecordingFallback(translated = "should not be used")
        val repository = DefaultTranslationRepository(fallback)

        val result = repository.translate("  Guten   Morgen! ", "de", "ar")

        assertEquals(
            TranslationResult.Success("صباح الخير", TranslationProvider.OFFLINE_DICTIONARY),
            result,
        )
        assertEquals(0, fallback.calls)
    }

    @Test
    fun englishDictionaryEntriesWorkOffline() = runTest {
        val repository = DefaultTranslationRepository(fallback = null)

        assertEquals(
            TranslationResult.Success("شكرًا", TranslationProvider.OFFLINE_DICTIONARY),
            repository.translate("Thank you", "en", "ar"),
        )
        assertEquals(
            TranslationResult.Success("مستشفى", TranslationProvider.OFFLINE_DICTIONARY),
            repository.translate("hospital", "en", "ar"),
        )
    }

    @Test
    fun germanSpecialCharactersAreFoundInDictionary() = runTest {
        val repository = DefaultTranslationRepository(fallback = null)

        assertEquals(
            TranslationResult.Success("شارع", TranslationProvider.OFFLINE_DICTIONARY),
            repository.translate("Straße", "de", "ar"),
        )
        assertEquals(
            TranslationResult.Success("سعيد", TranslationProvider.OFFLINE_DICTIONARY),
            repository.translate("GLÜCKLICH", "de", "ar"),
        )
    }

    @Test
    fun unknownWord_usesOnDeviceFallbackWhenAvailable() = runTest {
        val fallback = RecordingFallback(translated = "  ترجمة تجريبية  ")
        val repository = DefaultTranslationRepository(fallback)

        val result = repository.translate("Weltraum", "de", "ar")

        assertEquals(
            TranslationResult.Success("ترجمة تجريبية", TranslationProvider.ML_KIT_ON_DEVICE),
            result,
        )
        assertEquals(1, fallback.calls)
        assertEquals("Weltraum", fallback.lastText)
    }

    @Test
    fun fallbackFailure_degradesGracefullyInsteadOfCrashing() = runTest {
        val fallback = RecordingFallback(failure = IllegalStateException("model not downloaded / offline"))
        val repository = DefaultTranslationRepository(fallback)

        val result = repository.translate("Weltraum", "de", "ar")

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.MODEL_UNAVAILABLE),
            result,
        )
        assertEquals(1, fallback.calls)
    }

    @Test
    fun unknownWordWithoutFallback_reportsOfflineNotFound() = runTest {
        val repository = DefaultTranslationRepository(fallback = null)

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND),
            repository.translate("Weltraum", "de", "ar"),
        )
    }

    @Test
    fun blankFallbackResponse_reportsOfflineNotFound() = runTest {
        val repository = DefaultTranslationRepository(RecordingFallback(translated = "   "))

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND),
            repository.translate("Weltraum", "de", "ar"),
        )
    }

    @Test
    fun emptyAndPunctuationOnlyInput_isRejectedBeforeLookup() = runTest {
        val fallback = RecordingFallback(translated = "unused")
        val repository = DefaultTranslationRepository(fallback)

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.EMPTY_INPUT),
            repository.translate("   ", "de", "ar"),
        )
        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.EMPTY_INPUT),
            repository.translate(" ?! ", "de", "ar"),
        )
        assertEquals(0, fallback.calls)
    }

    @Test
    fun unsupportedLanguagePairs_areRejected() = runTest {
        val repository = DefaultTranslationRepository(RecordingFallback(translated = "unused"))

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.UNSUPPORTED_LANGUAGE),
            repository.translate("Hund", "fr", "ar"),
        )
        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.UNSUPPORTED_LANGUAGE),
            repository.translate("Hund", "de", "en"),
        )
    }

    @Test
    fun dictionaryIsSubstantialAndDistractorListIsUsable() {
        assertTrue(OfflineDictionary.size("de") >= 200)
        assertTrue(OfflineDictionary.size("en") >= 150)
        assertTrue(OfflineDictionary.translationsFor("de").size >= 100)
        assertTrue(OfflineDictionary.translationsFor("en").size >= 100)
        assertTrue(OfflineDictionary.lookup("Hund", "fr") == null)
        assertTrue(OfflineDictionary.translationsFor("fr").isEmpty())
    }
}
