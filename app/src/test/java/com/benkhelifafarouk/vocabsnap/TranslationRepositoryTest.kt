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
        private val byPair: Map<String, String> = emptyMap(),
    ) : MachineTranslationFallback {
        var calls: Int = 0
            private set
        var lastText: String? = null
            private set
        var lastSource: String? = null
            private set
        var lastTarget: String? = null
            private set

        override suspend fun translate(text: String, sourceLanguage: String, targetLanguage: String): String? {
            calls++
            lastText = text
            lastSource = sourceLanguage
            lastTarget = targetLanguage
            failure?.let { throw it }
            return byPair["$sourceLanguage>$targetLanguage"] ?: translated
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
        var lastSource: String? = null
            private set
        var lastTarget: String? = null
            private set

        override suspend fun lookup(text: String, sourceLanguage: String, targetLanguage: String): ContextEnrichment? {
            calls++
            lastText = text
            lastSource = sourceLanguage
            lastTarget = targetLanguage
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

        // Unknown language codes, same-language pairs, and foreign -> foreign are rejected.
        listOf(
            Triple("Hund", "xx", "ar"),
            Triple("Hund", "de", "de"),
            Triple("Hund", "ar", "ar"),
            Triple("Hund", "de", "en"),
            Triple("Hund", "fr", "de"),
            Triple("Hund", "ar", "xx"),
        ).forEach { (text, source, target) ->
            assertEquals(
                "expected $source -> $target to be rejected",
                TranslationResult.Unavailable(TranslationFailureReason.UNSUPPORTED_LANGUAGE),
                repository.translate(text, source, target),
            )
        }
        assertEquals(0, fallback.calls)
        assertEquals(0, context.calls)
    }

    // ── v0.3.0: expanded source languages, reverse mode and guardrails ──

    @Test
    fun newSourceLanguages_routeThroughOnDeviceFallbackWithHonestBadge() = runTest {
        val fallback = RecordingFallback(
            byPair = mapOf(
                "fr>ar" to "مرحبًا",
                "es>ar" to "أهلًا",
                "it>ar" to "سلام",
                "tr>ar" to "مرحبًا",
            ),
        )
        val context = FakeContextProvider(enrichment = null)
        val repository = DefaultTranslationRepository(fallback, context)

        listOf(
            Triple("bonjour", "fr", "مرحبًا"),
            Triple("hola", "es", "أهلًا"),
            Triple("ciao", "it", "سلام"),
            Triple("merhaba", "tr", "مرحبًا"),
        ).forEach { (text, language, expected) ->
            val contextCallsBefore = context.calls
            val result = success(repository.translate(text, language, "ar"))
            assertEquals(TranslationProvider.ML_KIT_ON_DEVICE, result.provider)
            assertEquals(expected, result.translatedText)
            assertEquals(language, fallback.lastSource)
            assertEquals("ar", fallback.lastTarget)
            assertEquals("$language -> ar should try the context provider first", contextCallsBefore + 1, context.calls)
            // ML Kit results must not pretend to have curated context.
            assertTrue(!result.entry.hasRichContext)
            assertNull(result.entry.noun)
            assertEquals(PartOfSpeech.OTHER, result.entry.partOfSpeech)
        }
        assertEquals(4, fallback.calls)
    }

    @Test
    fun onDeviceFallback_receivesTheRequestedLanguagePair() = runTest {
        val fallback = RecordingFallback(translated = "مرحبا")
        val repository = DefaultTranslationRepository(fallback)

        success(repository.translate("Bonjour", "fr", "ar"))

        assertEquals("fr", fallback.lastSource)
        assertEquals("ar", fallback.lastTarget)
        assertEquals("Bonjour", fallback.lastText)
    }

    @Test
    fun arabicToGerman_usesReversedOfflineLexicon() = runTest {
        val fallback = RecordingFallback(translated = "should not be used")
        val repository = DefaultTranslationRepository(fallback, contextProvider = null)

        val result = success(repository.translate("كلب", "ar", "de"))

        assertEquals(TranslationProvider.OFFLINE_DICTIONARY, result.provider)
        assertEquals("Hund", result.translatedText)
        assertEquals("كلب", result.entry.source)
        assertEquals(PartOfSpeech.NOUN, result.entry.partOfSpeech)
        assertEquals("der", result.entry.noun?.article)
        assertEquals("die Hunde", result.entry.noun?.plural)
        assertTrue(result.entry.examples.isNotEmpty())
        // Examples are swapped so the Arabic side is the source and German the meaning.
        assertEquals("الكلب يلعب في الحديقة.", result.entry.examples.first().source)
        assertEquals("Der Hund spielt im Garten.", result.entry.examples.first().arabic)
        assertTrue(result.entry.synonyms.contains("Köter"))
        assertTrue(result.entry.alternatives.isEmpty())
        assertEquals(0, fallback.calls)
    }

    @Test
    fun arabicToEnglish_usesReversedOfflineLexicon() = runTest {
        val fallback = RecordingFallback(translated = "should not be used")
        val repository = DefaultTranslationRepository(fallback, contextProvider = null)

        val result = success(repository.translate("مستشفى", "ar", "en"))

        assertEquals(TranslationProvider.OFFLINE_DICTIONARY, result.provider)
        assertEquals("hospital", result.translatedText)
        assertEquals(PartOfSpeech.NOUN, result.entry.partOfSpeech)
        assertEquals("hospitals", result.entry.noun?.plural)
        assertEquals("He is in the hospital.", result.entry.examples.first().arabic)
        assertEquals(0, fallback.calls)
    }

    @Test
    fun arabicToGerman_prefersContextPackBeforeOnDeviceFallback() = runTest {
        val fallback = RecordingFallback(translated = "should not be used")
        val context = FakeContextProvider(
            enrichment = ContextEnrichment(
                translatedText = "Aufzug",
                partOfSpeech = PartOfSpeech.NOUN,
                noun = NounInfo(article = "der", plural = "die Aufzüge"),
                examples = listOf(ExampleSentence("المصعد معطل.", "Der Aufzug ist kaputt.")),
            ),
        )
        val repository = DefaultTranslationRepository(fallback, context)

        val result = success(repository.translate("مصعد", "ar", "de"))

        assertEquals(TranslationProvider.CONTEXT_PACK, result.provider)
        assertEquals("Aufzug", result.translatedText)
        assertEquals("ar", context.lastSource)
        assertEquals("de", context.lastTarget)
        assertEquals(0, fallback.calls)
    }

    @Test
    fun arabicToFrench_usesOnDeviceFallback() = runTest {
        val fallback = RecordingFallback(byPair = mapOf("ar>fr" to "chien"))
        val repository = DefaultTranslationRepository(fallback)

        val result = success(repository.translate("كلب", "ar", "fr"))

        assertEquals(TranslationProvider.ML_KIT_ON_DEVICE, result.provider)
        assertEquals("chien", result.translatedText)
        assertEquals("ar", fallback.lastSource)
        assertEquals("fr", fallback.lastTarget)
    }

    @Test
    fun pairsWithoutBundledLexicon_reportNoOfflineDictionaryWhenFallbackMissing() = runTest {
        val repository = DefaultTranslationRepository(fallback = null, contextProvider = null)

        // French/Spanish/Italian/Turkish have no bundled lexicon.
        listOf("fr", "es", "it", "tr").forEach { language ->
            assertEquals(
                "expected $language -> ar to need the language pack",
                TranslationResult.Unavailable(TranslationFailureReason.NO_OFFLINE_DICTIONARY),
                repository.translate("bonjour", language, "ar"),
            )
        }
        // Arabic -> French/Spanish/Italian/Turkish have no reversed lexicon either.
        listOf("fr", "es", "it", "tr").forEach { language ->
            assertEquals(
                TranslationResult.Unavailable(TranslationFailureReason.NO_OFFLINE_DICTIONARY),
                repository.translate("مرحبا", "ar", language),
            )
        }
        // German/English do have an offline dictionary, so a miss is a normal offline miss.
        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND),
            repository.translate("Weltraum", "de", "ar"),
        )
        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND),
            repository.translate("مرحبا", "ar", "de"),
        )
    }

    @Test
    fun blankFallbackForNewLanguage_reportsNoOfflineDictionary() = runTest {
        val repository = DefaultTranslationRepository(RecordingFallback(translated = "   "))

        assertEquals(
            TranslationResult.Unavailable(TranslationFailureReason.NO_OFFLINE_DICTIONARY),
            repository.translate("bonjour", "fr", "ar"),
        )
    }

    @Test
    fun offlineModelNotDownloaded_degradesGracefullyForEveryPair() = runTest {
        val failure = IllegalStateException("ML Kit model not downloaded yet (offline)")
        val repository = DefaultTranslationRepository(RecordingFallback(failure = failure))

        listOf(
            Triple("bonjour", "fr", "ar"),
            Triple("hola", "es", "ar"),
            Triple("ciao", "it", "ar"),
            Triple("merhaba", "tr", "ar"),
            Triple("مرحبا", "ar", "fr"),
            Triple("Weltraum", "de", "ar"),
        ).forEach { (text, source, target) ->
            assertEquals(
                "expected graceful failure for $source -> $target",
                TranslationResult.Unavailable(TranslationFailureReason.MODEL_UNAVAILABLE),
                repository.translate(text, source, target),
            )
        }
    }

    @Test
    fun fallbackOutputIsSanitizedBeforeDisplay() = runTest {
        val fallback = RecordingFallback(translated = "  مرحبًا\u200B\nبالعالم\t ")
        val repository = DefaultTranslationRepository(fallback)

        val result = success(repository.translate("bonjour le monde", "fr", "ar"))

        assertEquals(TranslationProvider.ML_KIT_ON_DEVICE, result.provider)
        assertEquals("مرحبًا بالعالم", result.translatedText)
    }

    @Test
    fun contextPackOutputIsSanitizedToo() = runTest {
        val context = FakeContextProvider(
            enrichment = ContextEnrichment(translatedText = "  مصعد\u200F\nكهربائي  "),
        )
        val repository = DefaultTranslationRepository(fallback = null, contextProvider = context)

        val result = success(repository.translate("Aufzug", "de", "ar"))

        assertEquals(TranslationProvider.CONTEXT_PACK, result.provider)
        assertEquals("مصعد كهربائي", result.translatedText)
    }

    @Test
    fun blankOrInvisibleFallbackOutput_isTreatedAsMissing() = runTest {
        listOf("   ", "\n\t", "\u200B\u200E\uFEFF", "\u202A\u202C").forEach { invisible ->
            val repository = DefaultTranslationRepository(RecordingFallback(translated = invisible))

            assertEquals(
                "invisible output '$invisible' must not be shown as a translation",
                TranslationResult.Unavailable(TranslationFailureReason.OFFLINE_WORD_NOT_FOUND),
                repository.translate("Weltraum", "de", "ar"),
            )
            assertEquals(
                TranslationResult.Unavailable(TranslationFailureReason.NO_OFFLINE_DICTIONARY),
                repository.translate("bonjour", "fr", "ar"),
            )
        }
    }

    @Test
    fun dictionaryIsSubstantialAndDistractorListIsUsable() {
        assertTrue(OfflineDictionary.size("de") >= 200)
        assertTrue(OfflineDictionary.size("en") >= 150)
        assertTrue(OfflineDictionary.translationsFor("de").size >= 100)
        assertTrue(OfflineDictionary.translationsFor("en").size >= 100)
        assertTrue(OfflineDictionary.lookup("Hund", "fr") == null)
        assertTrue(OfflineDictionary.translationsFor("fr").isEmpty())

        // Reversed lookups exist for German and English only.
        assertEquals("Hund", OfflineDictionary.reverseEntry("كلب", "de")?.arabic)
        assertEquals("Buch", OfflineDictionary.reverseEntry("  كتاب ", "de")?.arabic)
        assertEquals("dog", OfflineDictionary.reverseEntry("كلب", "en")?.arabic)
        assertNull(OfflineDictionary.reverseEntry("كلب", "fr"))
        assertNull(OfflineDictionary.reverseEntry("", "de"))
        assertNull(OfflineDictionary.reverseEntry("كلمة غير موجودة", "de"))
    }
}
