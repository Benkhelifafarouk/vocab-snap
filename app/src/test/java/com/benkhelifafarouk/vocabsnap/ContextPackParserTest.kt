package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.translation.ContextPackParser
import com.benkhelifafarouk.vocabsnap.data.translation.PartOfSpeech
import com.benkhelifafarouk.vocabsnap.data.translation.TextContextPackProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContextPackParserTest {

    private val samplePack = """
        # sample pack
        pack: de-test
        language: de
        target: ar

        entry: Aufzug
        translation: مصعد
        pos: noun
        article: Der
        plural: die Aufzüge
        example: Der Aufzug ist kaputt. | المصعد معطل.
        example: Broken example without separator
        example:  | missing source
        synonym: Lift; Fahrstuhl
        alt: مصعد كهربائي; مصعد
        nuance: Common in northern Germany.
        unknown-key: ignored

        entry: Fehler
        translation: خطأ
        pos: verb
        example: Jeder macht mal einen Fehler. | الجميع يخطئ أحيانًا.

        entry: Ohne Übersetzung
        pos: noun
        article: das

        entry: Geduld
        translation: صبر
        article: die
        plural: -
    """.trimIndent()

    @Test
    fun parsesHeaderAndEntries() {
        val pack = ContextPackParser.parse(samplePack, fallbackId = "file.txt")

        assertNotNull(pack)
        pack!!
        assertEquals("de-test", pack.id)
        assertEquals("de", pack.sourceLanguage)
        assertEquals("ar", pack.targetLanguage)
        // "Ohne Übersetzung" has no translation and is dropped.
        assertEquals(listOf("Aufzug", "Fehler", "Geduld"), pack.entries.map { it.source })
    }

    @Test
    fun parsesNounGrammarAndExamples() {
        val aufzug = ContextPackParser.parse(samplePack)!!.entries.first()

        assertEquals("مصعد", aufzug.arabic)
        assertEquals(PartOfSpeech.NOUN, aufzug.partOfSpeech)
        assertEquals("der", aufzug.noun?.article)
        assertEquals("die Aufzüge", aufzug.noun?.plural)
        assertEquals(1, aufzug.examples.size)
        assertEquals("Der Aufzug ist kaputt.", aufzug.examples[0].source)
        assertEquals("المصعد معطل.", aufzug.examples[0].arabic)
        assertEquals(listOf("Lift", "Fahrstuhl"), aufzug.synonyms)
        assertEquals(listOf("مصعد كهربائي", "مصعد"), aufzug.alternatives)
        assertEquals("Common in northern Germany.", aufzug.nuance)
        assertTrue(aufzug.hasRichContext)
    }

    @Test
    fun malformedExamplesAndUnknownKeysAreSkipped() {
        val fehler = ContextPackParser.parse(samplePack)!!.entries[1]

        assertEquals(PartOfSpeech.VERB, fehler.partOfSpeech)
        assertNull(fehler.noun)
        assertEquals(1, fehler.examples.size)
        assertEquals("Jeder macht mal einen Fehler.", fehler.examples[0].source)
        assertTrue(fehler.synonyms.isEmpty())
    }

    @Test
    fun articleWithoutPos_isTreatedAsNounAndDashMeansNoPlural() {
        val geduld = ContextPackParser.parse(samplePack)!!.entries[2]

        assertEquals(PartOfSpeech.NOUN, geduld.partOfSpeech)
        assertEquals("die", geduld.noun?.article)
        assertNull(geduld.noun?.plural)
        assertTrue(geduld.noun!!.hasArticle)
        assertTrue(!geduld.noun!!.hasPlural)
    }

    @Test
    fun packWithoutSupportedLanguage_isRejected() {
        assertNull(ContextPackParser.parse("pack: x\nentry: Hund\ntranslation: كلب"))
        assertNull(ContextPackParser.parse("pack: x\nlanguage: ja\nentry: chien\ntranslation: كلب"))
        assertNull(ContextPackParser.parse("pack: x\nlanguage: xx\nentry: chien\ntranslation: كلب"))
        assertNull(ContextPackParser.parse(""))
        // Every supported source language is accepted, including the new v0.3.0 ones.
        assertNotNull(ContextPackParser.parse("pack: fr-test\nlanguage: fr\nentry: chien\ntranslation: كلب"))
    }

    @Test
    fun packWithoutEntries_isStillValidButEmpty() {
        val pack = ContextPackParser.parse("pack: empty\nlanguage: en\n# nothing here")
        assertNotNull(pack)
        assertTrue(pack!!.entries.isEmpty())
        assertEquals("ar", pack.targetLanguage)
    }

    @Test
    fun partOfSpeechFromKey_isCaseInsensitiveAndFallsBackToOther() {
        assertEquals(PartOfSpeech.NOUN, PartOfSpeech.fromKey("NOUN"))
        assertEquals(PartOfSpeech.ADJECTIVE, PartOfSpeech.fromKey(" adjective "))
        assertEquals(PartOfSpeech.OTHER, PartOfSpeech.fromKey("conjunction?"))
        assertEquals(PartOfSpeech.OTHER, PartOfSpeech.fromKey(null))
    }

    @Test
    fun provider_matchesCaseInsensitivelyAndIgnoresOtherTargets() = runTest {
        val provider = TextContextPackProvider.fromRawPacks(listOf("de-test.txt" to samplePack))

        val hit = provider.lookup("  AUFZUG ", "de", "ar")
        assertNotNull(hit)
        assertEquals("مصعد", hit!!.translatedText)
        assertEquals("der", hit.noun?.article)

        assertNull(provider.lookup("Aufzug", "de", "en"))
        assertNull(provider.lookup("Aufzug", "en", "ar"))
        assertNull(provider.lookup("Weltraum", "de", "ar"))
        assertEquals(3, provider.size("de"))
        assertEquals(0, provider.size("en"))
    }

    @Test
    fun provider_reverseLookupSwapsArabicSourceAndForeignMeaning() = runTest {
        val provider = TextContextPackProvider.fromRawPacks(listOf("de-test.txt" to samplePack))

        val hit = provider.lookup("  مصعد ", "ar", "de")
        assertNotNull(hit)
        assertEquals("Aufzug", hit!!.translatedText)
        assertEquals(PartOfSpeech.NOUN, hit.partOfSpeech)
        assertEquals("der", hit.noun?.article)
        assertEquals("die Aufzüge", hit.noun?.plural)
        assertEquals(
            listOf(com.benkhelifafarouk.vocabsnap.data.translation.ExampleSentence("المصعد معطل.", "Der Aufzug ist kaputt.")),
            hit.examples,
        )
        assertTrue(hit.alternatives.isEmpty())
        assertEquals("Common in northern Germany.", hit.nuance)

        // Verb entry keeps its part of speech in reverse.
        val fehler = provider.lookup("خطأ", "ar", "de")
        assertNotNull(fehler)
        assertEquals("Fehler", fehler!!.translatedText)
        assertEquals(PartOfSpeech.VERB, fehler.partOfSpeech)

        // Reverse lookups only exist for the pack's source language (de), not en/fr.
        assertNull(provider.lookup("مصعد", "ar", "en"))
        assertNull(provider.lookup("مصعد", "ar", "fr"))
        assertNull(provider.lookup("مصعد", "ar", "tr"))
        // Unknown Arabic words and non-Arabic sources do not match.
        assertNull(provider.lookup("كلمة غير موجودة", "ar", "de"))
        assertNull(provider.lookup("مصعد", "fr", "ar"))
        assertNull(provider.lookup("   ", "ar", "de"))
    }

    @Test
    fun bundledContextPackAssets_parseCleanlyAndDoNotOverlapTheLexicon() {
        val dePack = readAsset("context_packs/de_study.txt")
        val enPack = readAsset("context_packs/en_study.txt")

        val parsedDe = ContextPackParser.parse(dePack, "de_study.txt")
        val parsedEn = ContextPackParser.parse(enPack, "en_study.txt")

        assertNotNull(parsedDe)
        assertNotNull(parsedEn)
        parsedDe!!
        parsedEn!!
        assertEquals("de-study", parsedDe.id)
        assertEquals("en-study", parsedEn.id)
        assertEquals("de", parsedDe.sourceLanguage)
        assertEquals("en", parsedEn.sourceLanguage)
        assertTrue("expected at least 40 German pack entries", parsedDe.entries.size >= 40)
        assertTrue("expected at least 40 English pack entries", parsedEn.entries.size >= 40)

        parsedDe.entries.forEach { entry ->
            assertEquals(PartOfSpeech.NOUN, entry.partOfSpeech)
            assertTrue(
                "German pack nouns need a der/die/das article: ${entry.source}",
                entry.noun?.article in setOf("der", "die", "das"),
            )
            assertTrue("${entry.source} needs examples", entry.examples.isNotEmpty())
            assertTrue("${entry.source} examples must be well-formed", entry.examples.all { it.source.isNotBlank() && it.arabic.isNotBlank() })
        }
        parsedEn.entries.forEach { entry ->
            assertEquals(PartOfSpeech.NOUN, entry.partOfSpeech)
            assertTrue("${entry.source} needs examples", entry.examples.isNotEmpty())
        }

        // Context packs are the second source; words already in the lexicon must not be duplicated there.
        val provider = TextContextPackProvider(listOf(parsedDe, parsedEn))
        parsedDe.entries.forEach { entry ->
            assertNull(
                "German pack entry overlaps the offline lexicon: ${entry.source}",
                com.benkhelifafarouk.vocabsnap.data.translation.OfflineDictionary.lookup(entry.source, "de"),
            )
        }
        parsedEn.entries.forEach { entry ->
            assertNull(
                "English pack entry overlaps the offline lexicon: ${entry.source}",
                com.benkhelifafarouk.vocabsnap.data.translation.OfflineDictionary.lookup(entry.source, "en"),
            )
        }
        assertEquals(parsedDe.entries.size, provider.size("de"))
        assertEquals(parsedEn.entries.size, provider.size("en"))
    }

    private fun readAsset(relativePath: String): String {
        val candidates = listOf(
            File("src/main/assets", relativePath),
            File("app/src/main/assets", relativePath),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Asset not found from ${File(".").absolutePath}: $relativePath")
        return file.readText(Charsets.UTF_8)
    }
}
