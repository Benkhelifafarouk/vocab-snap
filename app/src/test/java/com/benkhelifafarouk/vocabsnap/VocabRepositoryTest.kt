package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.VocabRepository
import com.benkhelifafarouk.vocabsnap.domain.MasteryPolicy
import com.benkhelifafarouk.vocabsnap.domain.toHistoryStats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabRepositoryTest {

    @Test
    fun saveSearch_deduplicatesByNormalizedWordAndLanguage() = runTest {
        val store = FakeVocabularyStore()
        val repository = VocabRepository(store)

        val first = repository.saveSearch("Hund", "de", "كلب", now = 1_000L)
        val second = repository.saveSearch("  hund! ", "de", "كلب", now = 2_000L)

        assertTrue(first.isNew)
        assertFalse(second.isNew)
        assertEquals(first.word.id, second.word.id)
        assertEquals(1_000L, second.word.createdAt)
        assertEquals(2_000L, second.word.lastSearchedAt)
        assertEquals(2, second.word.searchCount)
        assertEquals("hund", second.word.word)
        assertEquals(1, store.getAll().size)

        // Same spelling in another source language is a separate vocabulary item.
        val english = repository.saveSearch("Hund", "en", "كلب", now = 3_000L)
        assertTrue(english.isNew)
        assertEquals(2, store.getAll().size)
    }

    @Test
    fun saveSearch_preservesLearningProgressAndUpdatesTranslation() = runTest {
        val store = FakeVocabularyStore()
        val repository = VocabRepository(store)
        val saved = repository.saveSearch("Hund", "de", "كلب", now = 1_000L)
        repository.recordQuizAttempt(saved.word.id, meaningCorrect = false, spellingCorrect = false, now = 1_500L)
        repository.toggleStar(saved.word.id)

        val repeat = repository.saveSearch("Hund", "de", "كلب منزلي", now = 2_000L)

        assertFalse(repeat.isNew)
        assertEquals("كلب منزلي", repeat.word.translationArabic)
        assertEquals(2, repeat.word.searchCount)
        assertEquals(2, repeat.word.errorCount)
        assertEquals(1, repeat.word.quizAttempts)
        assertEquals(0, repeat.word.correctStreak)
        assertTrue(repeat.word.starred)
        assertTrue(repeat.word.needsReview)
    }

    @Test
    fun historyStats_countsNewStrugglingMasteredAndAlmost() = runTest {
        val store = FakeVocabularyStore()
        val repository = VocabRepository(store)

        val newWord = repository.saveSearch("Hund", "de", "كلب", now = 1_000L)
        val almost = repository.saveSearch("Katze", "de", "قطة", now = 2_000L)
        val struggling = repository.saveSearch("Buch", "de", "كتاب", now = 3_000L)
        val mastered = repository.saveSearch("Haus", "de", "منزل", now = 4_000L)

        repository.recordQuizAttempt(almost.word.id, meaningCorrect = true, spellingCorrect = true, now = 5_000L)
        repository.recordQuizAttempt(struggling.word.id, meaningCorrect = true, spellingCorrect = false, now = 6_000L)
        repository.recordQuizAttempt(mastered.word.id, meaningCorrect = true, spellingCorrect = true, now = 7_000L)
        repository.recordQuizAttempt(mastered.word.id, meaningCorrect = true, spellingCorrect = true, now = 8_000L)

        val stats = store.observeAll().first().toHistoryStats()

        assertEquals(4, stats.total)
        assertEquals(1, stats.newCount)
        assertEquals(1, stats.unquizzedCount)
        assertEquals(1, stats.strugglingCount)
        assertEquals(1, stats.masteredCount)
        assertEquals(1, stats.almostCount)
        assertEquals(0, repository.getWord(newWord.word.id)!!.quizAttempts)
    }

    @Test
    fun recordQuizAttempt_returnsNullForMissingWord() = runTest {
        val repository = VocabRepository(FakeVocabularyStore())
        assertNull(repository.recordQuizAttempt(999L, true, true, now = 1_000L))
    }

    @Test
    fun toggleStar_andDeleteWorkOnStoredWords() = runTest {
        val store = FakeVocabularyStore()
        val repository = VocabRepository(store)
        val saved = repository.saveSearch("Hund", "de", "كلب", now = 1_000L)

        assertTrue(repository.toggleStar(saved.word.id))
        assertTrue(store.getById(saved.word.id)!!.starred)
        assertFalse(repository.toggleStar(saved.word.id))
        assertFalse(store.getById(saved.word.id)!!.starred)

        repository.deleteWord(saved.word.id)
        assertNull(store.getById(saved.word.id))
        assertTrue(store.getAll().isEmpty())
    }

    @Test
    fun masteredWordIsNotCountedAsStrugglingEvenWithPastErrors() {
        val word = testWord(
            id = 1L,
            masteryLevel = MasteryPolicy.LEVEL_MASTERED,
            errorCount = 4,
            correctStreak = 2,
            quizAttempts = 5,
            needsReview = false,
        )
        val stats = listOf(word).toHistoryStats()
        assertFalse(MasteryPolicy.isStruggling(word))
        assertEquals(0, stats.strugglingCount)
        assertEquals(1, stats.masteredCount)
    }
}
