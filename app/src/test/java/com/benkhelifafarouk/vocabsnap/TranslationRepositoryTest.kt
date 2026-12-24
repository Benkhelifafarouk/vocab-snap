package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.translation.ContextEnrichment
import com.benkhelifafarouk.vocabsnap.data.translation.ContextProvider
import com.benkhelifafarouk.vocabsnap.data.translation.DefaultTranslationRepository
import com.benkhelifafarouk.vocabsnap.data.translation.ExampleSentence
import com.benkhelifafarouk.vocabsnap.data.translation.MachineTranslationFallback
import com.benkhelifafarouk.vocabsnap.data.translation.NounInfo
import com.benkhelifafarouk.vocabsnap.data.translation.OfflineDictionary
import com.benkhelifafarouk.vocabsnap.data.translation.PartOfSpeech
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationFailureReason
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationProvider
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    private class FakeContextProvider(
        private val enrichment: ContextEnrichment? = null,
        private val failure: Throwable? = null,
    ) : ContextProvider {
        var calls: Int = 0
            private set
        var lastText: String? = null
            private set

        override suspend fun lookup(text: String, sourceLanguage: String, targetLanguage: String): ContextEnrichment? {
            calls++
            lastText = text
            failure?.let { throw it }
            return enrichment
        }
    }

    private fun success(result: TranslationResult): TranslationResult.Success {
        assertTrue("Expected Success but was $result", result is TranslationResult.Success)
        return result as TranslationResult.Success
    }

    private val contextEnrichment = ContextEnrichment(
        translatedText = "مصعد",
        partOfSpeech = PartOfSpeech.NOUN,
        noun = NounInfo(article = "der", plural = "die Aufzüge"),
        examples = listOf(ExampleSentence("Der Aufzug ist kaputt.", "المصعد معطل.")),
        synonyms = listOf("Lift"),
        alternatives = listOf("مصعد كهربائي"),
        nuance = "Common in northern Germany.",
    )

    @Test
    fun bundledDictionaryHit_isReturnedWithoutCallingFallbackOrContextProvider() = runTest {
        val fallback = RecordingFallback(translated = "should not be used")
        val context = FakeContextProvider(enrichment = contextEnrichment)
        val repository = DefaultTranslationRepository(fallback, context)

        val result = success(repository.translate("  Guten   Morgen! ", "de", "ar"))

        assertEquals(TranslationProvider.OFFLINE_DICTIONARY, result.provider)
        assertEquals("صباح الخير", result.translatedText)
        assertEquals(0, fallback.calls)
        assertEquals(0, context.calls)
    }

    @Test
    fun bundledDictionaryHit_carriesGrammarExamplesAndNuance() = runTest {
        val repository = DefaultTranslationRepository(fallback = null)

        val result = success(repository.translate("Hund", "de", "ar"))

        assertEquals(TranslationProvider.OFFLINE_DICTIONARY, result.provider)
        assertEquals(PartOfSpeech.NOUN, result.entry.partOfSpeech)
        assertEquals("der", result.entry.noun?.article)
        assertEquals("die Hunde", result.entry.noun?.plural)
        assertTrue(result.entry.examples.isNotEmpty())
        assertTrue(result.entry.examples.all { it.source.isNotBlank() && it.arabic.isNotBlank() })
    }

    @Test
    fun englishDictionaryEntriesWorkOffline() = runTest {
        val repository = DefaultTranslationRepository(fallback = null)

        val thankYou = success(repository.translate("Thank you", "en", "ar"))
        assertEquals("شكرًا", thankYou.translatedText)
        assertEquals(TranslationProvider.OFFLINE_DICTIONARY, thankYou.provider)
        assertEquals(PartOfSpeech.PHRASE, thankYou.entry.partOfSpeech)

        val hospital = success(repository.translate("hospital", "en", "ar"))
        assertEquals("مستشفى", hospital.translatedText)
        assertEquals("hospitals", hospital.entry.noun?.plural)
    }

    @Test
    fun germanSpecialCharactersAreFoundInDictionary() = runTest {
        val repository = DefaultTranslationRepository(fallback = null)

        val strasse = success(repository.translate("Straße", "de", "ar"))
        assertEquals("شارع", strasse.translatedText)
        assertEquals("die", strasse.entry.noun?.article)
        assertEquals("die Straßen", strasse.entry.noun?.plural)

        val happy = success(repository.translate("GLÜCKLICH", "de", "ar"))
        assertEquals("سعيد", happy.translatedText)
        assertEquals(PartOfSpeech.ADJECTIVE, happy.entry.partOfSpeech)
    }

    @Test
    fun unknownWord_usesContextPackBeforeOnDeviceFallback() = runTest {
        val fallback = RecordingFallback(translated = "should not be used")
        val context = FakeContextProvider(enrichment = contextEnrichment)
        val repository = DefaultTranslationRepository(fallback, context)

        val result = success(repository.translate("Aufzug", "de", "ar"))

        assertEquals(TranslationProvider.CONTEXT_PACK, result.provider)
        assertEquals("مصعد", result.translatedText)
        assertEquals("Aufzug", result.entry.source)
        assertEquals("der", result.entry.noun?.article)
        assertEquals(1, result.entry.examples.size)
        assertEquals(listOf("Lift"), result.entry.synonyms)
        assertEquals(1, context.calls)
        assertEquals(0, fallback.calls)
    }

    @Test
    fun contextProviderWithoutMatch_fallsThroughToOnDeviceFallback() = runTest {
        val fallback = RecordingFallback(translated = "ترجمة تجريبية")
        val context = FakeContextProvider(enrichment = null)
        val repository = DefaultTranslationRepository(fallback, context)

        val result = success(repository.translate("Weltraum", "de", "ar"))

        assertEquals(TranslationProvider.ML_KIT_ON_DEVICE, result.provider)
        assertEquals(1, context.calls)
        assertEquals(1, fallback.calls)
    }

    @Test
    fun failingContextProvider_doesNotBlockOnDeviceFallback() = runTest {
        val fallback = RecordingFallback(translated = "ترجمة تجريبية")
        val context = FakeContextProvider(failure = IllegalStateException("provider offline"))
        val repository = DefaultTranslationRepository(fallback, context)

        val result = success(repository.translate("Weltraum", "de", "ar"))

        assertEquals(TranslationProvider.ML_KIT_ON_DEVICE, result.provider)
        assertEquals("ترجمة تجريبية", result.translatedText)
        assertEquals(1, context.calls)
        assertEquals(1, fallback.calls)
    }

    @Test
    fun blankContextTranslation_isIgnoredAndFallsThrough() = runTest {
        val fallback = RecordingFallback(translated = "ترجمة تجريبية")
        val context = FakeContextProvider(enrichment = ContextEnrichment(translatedText = "   "))
        val repository = DefaultTranslationRepository(fallback, context)

        val result = success(repository.translate("Weltraum", "de", "ar"))

        assertEquals(TranslationProvider.ML_KIT_ON_DEVICE, result.provider)
        assertEquals(1, fallback.calls)
    }

    @Test
    fun onDeviceTranslation_isHonestAboutMissingRichContext() = runTest {
        val fallback = RecordingFallback(translated = "  ترجمة تجريبية  ")
        val repository = DefaultTranslationRepository(fallback, contextProvider = null)

        val result = success(repository.translate("Weltraum", "de", "ar"))

        assertEquals(TranslationProvider.ML_KIT_ON_DEVICE, result.provider)
        assertEquals("ترجمة تجريبية", result.translatedText)
        assertEquals(PartOfSpeech.OTHER, result.entry.partOfSpeech)
        assertNull(result.entry.noun)
        assertTrue(result.entry.examples.isEmpty())
        assertTrue(result.entry.synonyms.isEmpty())
        assertTrue(result.entry.alternatives.isEmpty())
        assertNull(result.entry.nuance)
        assertTrue(!result.entry.hasRichContext)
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
    fun unknownWordWithoutAnySource_reportsOfflineNotFound() = runTest {
        val repository = DefaultTranslationRepository(fallback = null, contextProvider = null)

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND),
            repository.translate("Weltraum", "de", "ar"),
        )
    }

    @Test
    fun unknownWordWithEmptyContextProvider_reportsOfflineNotFound() = runTest {
        val context = FakeContextProvider(enrichment = null)
        val repository = DefaultTranslationRepository(fallback = null, contextProvider = context)

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND),
            repository.translate("Weltraum", "de", "ar"),
        )
        assertEquals(1, context.calls)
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
    fun emptyAndPunctuationOnlyInput_isRejectedBeforeAnyLookup() = runTest {
        val fallback = RecordingFallback(translated = "unused")
        val context = FakeContextProvider(enrichment = contextEnrichment)
        val repository = DefaultTranslationRepository(fallback, context)

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.EMPTY_INPUT),
            repository.translate("   ", "de", "ar"),
        )
        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.EMPTY_INPUT),
            repository.translate(" ?! ", "de", "ar"),
        )
        assertEquals(0, fallback.calls)
        assertEquals(0, context.calls)
    }

    @Test
    fun unsupportedLanguagePairs_areRejected() = runTest {
        val fallback = RecordingFallback(translated = "unused")
        val context = FakeContextProvider(enrichment = contextEnrichment)
        val repository = DefaultTranslationRepository(fallback, context)

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.UNSUPPORTED_LANGUAGE),
            repository.translate("Hund", "fr", "ar"),
        )
        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.UNSUPPORTED_LANGUAGE),
            repository.translate("Hund", "de", "en"),
        )
        assertEquals(0, fallback.calls)
        assertEquals(0, context.calls)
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
