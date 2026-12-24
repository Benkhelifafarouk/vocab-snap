package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.domain.MasteryPolicy
import com.benkhelifafarouk.vocabsnap.domain.QuizFilter
import com.benkhelifafarouk.vocabsnap.domain.QuizQueueBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizQueueBuilderTest {

    private val newA = testWord(id = 1L, word = "Apfel", translationArabic = "تفاحة", createdAt = 100L)
    private val newB = testWord(id = 2L, word = "Brot", translationArabic = "خبز", createdAt = 200L)
    private val almost = testWord(
        id = 3L,
        word = "Katze",
        translationArabic = "قطة",
        createdAt = 300L,
        masteryLevel = MasteryPolicy.LEVEL_ALMOST,
        correctStreak = 1,
        quizAttempts = 1,
    )
    private val wrongLow = testWord(
        id = 4L,
        word = "Buch",
        translationArabic = "كتاب",
        createdAt = 400L,
        masteryLevel = MasteryPolicy.LEVEL_LEARNING,
        errorCount = 1,
        quizAttempts = 2,
        needsReview = true,
    )
    private val wrongHigh = testWord(
        id = 5L,
        word = "Haus",
        translationArabic = "منزل",
        createdAt = 500L,
        masteryLevel = MasteryPolicy.LEVEL_LEARNING,
        errorCount = 3,
        quizAttempts = 3,
        needsReview = true,
    )
    private val mastered = testWord(
        id = 6L,
        word = "Straße",
        translationArabic = "شارع",
        createdAt = 600L,
        masteryLevel = MasteryPolicy.LEVEL_MASTERED,
        errorCount = 2,
        correctStreak = 2,
        quizAttempts = 4,
    )
    private val allWords = listOf(mastered, newB, wrongLow, almost, newA, wrongHigh)

    @Test
    fun smartReview_excludesMasteredAndOrdersWrongThenAlmostThenNew() {
        val ids = QuizQueueBuilder.build(allWords, QuizFilter.SMART).map { it.id }
        assertEquals(listOf(5L, 4L, 3L, 1L, 2L), ids)
    }

    @Test
    fun allHistory_containsEveryWordWithMasteredLast() {
        val ids = QuizQueueBuilder.build(allWords, QuizFilter.ALL).map { it.id }
        assertEquals(listOf(5L, 4L, 3L, 1L, 2L, 6L), ids)
    }

    @Test
    fun newOnly_containsUnquizzedWordsInCreationOrder() {
        val ids = QuizQueueBuilder.build(allWords, QuizFilter.NEW).map { it.id }
        assertEquals(listOf(1L, 2L), ids)
    }

    @Test
    fun wrongOnly_containsStrugglingWordsWithMostErrorsFirst() {
        val ids = QuizQueueBuilder.build(allWords, QuizFilter.WRONG).map { it.id }
        assertEquals(listOf(5L, 4L), ids)
    }

    @Test
    fun buildSingle_returnsOnlyTheRequestedWordForPracticeFromHistory() {
        assertEquals(listOf(4L), QuizQueueBuilder.buildSingle(allWords, 4L).map { it.id })
        assertEquals(listOf(6L), QuizQueueBuilder.buildSingle(allWords, 6L).map { it.id })
        assertTrue(QuizQueueBuilder.buildSingle(allWords, 999L).isEmpty())
    }

    @Test
    fun fromRoute_parsesKnownRoutesAndFallsBackToSmart() {
        assertEquals(QuizFilter.SMART, QuizFilter.fromRoute("smart"))
        assertEquals(QuizFilter.ALL, QuizFilter.fromRoute("ALL"))
        assertEquals(QuizFilter.NEW, QuizFilter.fromRoute("new"))
        assertEquals(QuizFilter.WRONG, QuizFilter.fromRoute("wrong"))
        assertEquals(QuizFilter.SMART, QuizFilter.fromRoute(null))
        assertEquals(QuizFilter.SMART, QuizFilter.fromRoute("unknown"))
    }
}
