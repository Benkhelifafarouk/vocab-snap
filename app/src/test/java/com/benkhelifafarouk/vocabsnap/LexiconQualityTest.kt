package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.translation.DictionaryEntry
import com.benkhelifafarouk.vocabsnap.data.translation.NounInfo
import com.benkhelifafarouk.vocabsnap.data.translation.OfflineDictionary
import com.benkhelifafarouk.vocabsnap.data.translation.PartOfSpeech
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the quality of the curated lexicons: every entry must be well formed, nouns
 * must carry German articles, and the lookup keys must stay stable for history dedup.
 */
class LexiconQualityTest {

    private val german = OfflineDictionary.allEntries(Languages.GERMAN)
    private val english = OfflineDictionary.allEntries(Languages.ENGLISH)

    @Test
    fun everyEntryIsWellFormed() {
        (german + english).forEach { entry ->
            assertTrue("blank source in $entry", entry.source.isNotBlank())
            assertTrue("blank translation in $entry", entry.arabic.isNotBlank())
            assertTrue("too many examples in ${entry.source}", entry.examples.size <= 3)
            entry.examples.forEach { example ->
                assertTrue("blank example source in ${entry.source}", example.source.isNotBlank())
                assertTrue("blank example translation in ${entry.source}", example.arabic.isNotBlank())
                assertFalse("example has no separator marker in ${entry.source}", example.arabic.contains('|'))
            }
            entry.synonyms.forEach { assertTrue("blank synonym in ${entry.source}", it.isNotBlank()) }
            entry.alternatives.forEach { assertTrue("blank alternative in ${entry.source}", it.isNotBlank()) }
            entry.nuance?.let { assertTrue("blank nuance in ${entry.source}", it.isNotBlank()) }
        }
    }

    @Test
    fun lookupKeysAreUniqueAndNormalized() {
        listOf(Languages.GERMAN to german, Languages.ENGLISH to english).forEach { (language, entries) ->
            val keys = entries.map { TextNormalizer.lookupKey(it.source) }
            assertEquals("duplicate lookup keys in $language", keys.size, keys.toSet().size)
            entries.forEach { entry ->
                assertEquals(entry, OfflineDictionary.entry(entry.source, language))
                assertEquals(entry, OfflineDictionary.entry("  ${entry.source}  ", language))
                // "ß" uppercases to "SS", so only round-trippable words can be case-folded safely.
                if (!entry.source.contains('ß')) {
                    assertEquals(entry, OfflineDictionary.entry("  ${entry.source.uppercase(java.util.Locale.ROOT)} ", language))
                }
            }
        }
    }

    @Test
    fun germanNounsAlwaysCarryAnArticleAndPluralHint() {
        val nouns = german.filter { it.partOfSpeech == PartOfSpeech.NOUN }
        assertTrue("expected a large noun section", nouns.size >= 100)
        nouns.forEach { entry ->
            val noun = entry.noun
            assertNotNull("German noun without NounInfo: ${entry.source}", noun)
            assertTrue(
                "German noun with invalid article (${noun?.article}): ${entry.source}",
                noun?.article in setOf("der", "die", "das"),
            )
            noun?.plural?.let { plural ->
                assertTrue(
                    "German plural should start with 'die': ${entry.source} -> $plural",
                    plural.startsWith("die "),
                )
            }
            assertTrue("German noun without examples: ${entry.source}", entry.examples.isNotEmpty())
        }
    }

    @Test
    fun englishNounsCarryPluralHintsAndExamples() {
        val nouns = english.filter { it.partOfSpeech == PartOfSpeech.NOUN }
        assertTrue("expected a large noun section", nouns.size >= 60)
        nouns.forEach { entry ->
            val noun = entry.noun
            assertNotNull("English noun without NounInfo: ${entry.source}", noun)
            assertNull("English nouns should not claim a German article: ${entry.source}", noun?.article)
            assertTrue(
                "English noun needs a plural hint or an explicit uncountable note: ${entry.source}",
                noun?.hasPlural == true || !entry.nuance.isNullOrBlank(),
            )
            assertTrue("English noun without examples: ${entry.source}", entry.examples.isNotEmpty())
        }
    }

    @Test
    fun curatedEntriesProvideRichContext() {
        listOf(Languages.GERMAN to german, Languages.ENGLISH to english).forEach { (language, entries) ->
            val withExamples = entries.count { it.examples.isNotEmpty() }
            val withGrammar = entries.count { it.noun?.isEmpty == false }
            val withNuance = entries.count { !it.nuance.isNullOrBlank() }
            val withAlternatives = entries.count { it.alternatives.isNotEmpty() }
            val withSynonyms = entries.count { it.synonyms.isNotEmpty() }

            // German nouns all carry article/plural hints; English only has plural hints for countables.
            val minGrammar = if (language == Languages.GERMAN) 70 else 50
            assertTrue("$language: too few entries with examples ($withExamples/${entries.size})", withExamples >= entries.size * 70 / 100)
            assertTrue("$language: too few grammar hints ($withGrammar)", withGrammar >= minGrammar)
            assertTrue("$language: too few nuance notes ($withNuance)", withNuance >= 25)
            assertTrue("$language: too few alternative translations ($withAlternatives)", withAlternatives >= 25)
            assertTrue("$language: too few synonym sets ($withSynonyms)", withSynonyms >= 8)
            assertTrue("$language: every part of speech should be represented", entries.map { it.partOfSpeech }.toSet().size >= 7)
        }
    }

    @Test
    fun grammarSpotChecksMatchKnownGerman() {
        assertEquals("der", OfflineDictionary.entry("Hund", "de")?.noun?.article)
        assertEquals("die Hunde", OfflineDictionary.entry("Hund", "de")?.noun?.plural)
        assertEquals("das", OfflineDictionary.entry("Buch", "de")?.noun?.article)
        assertEquals("die Bücher", OfflineDictionary.entry("Buch", "de")?.noun?.plural)
        assertEquals("die", OfflineDictionary.entry("Frau", "de")?.noun?.article)
        assertEquals("die Frauen", OfflineDictionary.entry("Frau", "de")?.noun?.plural)
        assertEquals("das", OfflineDictionary.entry("Mädchen", "de")?.noun?.article)
        assertEquals("die Mädchen", OfflineDictionary.entry("Mädchen", "de")?.noun?.plural)
        assertNull("Wasser has no plural", OfflineDictionary.entry("Wasser", "de")?.noun?.plural)

        val danke = OfflineDictionary.entry("Danke!", "de")
        assertEquals(PartOfSpeech.PHRASE, danke?.partOfSpeech)
        assertEquals("شكرًا", danke?.arabic)
        assertTrue(danke?.examples?.isNotEmpty() == true)
        assertTrue(danke?.alternatives?.isNotEmpty() == true)
    }

    @Test
    fun nounInfoHelpersBehave() {
        assertTrue(NounInfo(article = "der", plural = "die Hunde").hasArticle)
        assertTrue(NounInfo(article = "der", plural = "die Hunde").hasPlural)
        assertFalse(NounInfo(article = "der", plural = null).hasPlural)
        assertTrue(NounInfo(article = null, plural = "houses").hasPlural)
        assertTrue(NounInfo(article = null, plural = null).isEmpty)
        assertFalse(NounInfo(article = null, plural = "houses").isEmpty)
    }

    @Test
    fun mergedWithFillsGapsWithoutOverwriting() {
        val base = DictionaryEntry(source = "Hund", arabic = "كلب", partOfSpeech = PartOfSpeech.NOUN)
        val extra = DictionaryEntry(
            source = "Hund",
            arabic = "كلب آخر",
            partOfSpeech = PartOfSpeech.VERB,
            noun = NounInfo(article = "der", plural = "die Hunde"),
            synonyms = listOf("Köter"),
            nuance = "note",
        )

        val merged = base.mergedWith(extra)

        assertEquals("كلب", merged.arabic)
        assertEquals(PartOfSpeech.NOUN, merged.partOfSpeech)
        assertEquals("der", merged.noun?.article)
        assertEquals(listOf("Köter"), merged.synonyms)
        assertEquals("note", merged.nuance)
    }
}
