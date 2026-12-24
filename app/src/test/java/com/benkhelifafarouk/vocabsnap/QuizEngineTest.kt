package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.VocabRepository
import com.benkhelifafarouk.vocabsnap.domain.MasteryBadge
import com.benkhelifafarouk.vocabsnap.domain.MasteryPolicy
import com.benkhelifafarouk.vocabsnap.domain.QuizFilter
import com.benkhelifafarouk.vocabsnap.domain.QuizSessionQueue
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizEngineTest {

    @Test
    fun firstCorrectAttempt_movesNewWordToAlmostThere() {
        val outcome = MasteryPolicy.applyAttempt(
            word = testWord(id = 1L),
            meaningCorrect = true,
            spellingCorrect = true,
            now = 2_000L,
        )

        assertFalse(outcome.requeue)
        assertFalse(outcome.becameMastered)
        assertEquals(0, outcome.errorDelta)
        assertEquals(MasteryPolicy.LEVEL_ALMOST, outcome.word.masteryLevel)
        assertEquals(1, outcome.word.correctStreak)
        assertEquals(1, outcome.word.quizAttempts)
        assertEquals(0, outcome.word.errorCount)
        assertFalse(outcome.word.needsReview)
        assertEquals(2_000L, outcome.word.lastQuizzedAt)
        assertEquals(MasteryBadge.ALMOST, MasteryPolicy.badgeFor(outcome.word))
        assertFalse(MasteryPolicy.isNew(outcome.word))
        assertFalse(MasteryPolicy.isStruggling(outcome.word))
        assertFalse(MasteryPolicy.isMastered(outcome.word))
    }

    @Test
    fun secondConsecutiveCorrectAttempt_mastersTheWord() {
        val first = MasteryPolicy.applyAttempt(testWord(id = 1L), true, true, now = 2_000L)
        val second = MasteryPolicy.applyAttempt(first.word, true, true, now = 3_000L)

        assertTrue(second.becameMastered)
        assertFalse(second.requeue)
        assertEquals(MasteryPolicy.LEVEL_MASTERED, second.word.masteryLevel)
        assertEquals(2, second.word.correctStreak)
        assertEquals(2, second.word.quizAttempts)
        assertFalse(second.word.needsReview)
        assertTrue(MasteryPolicy.isMastered(second.word))
        assertFalse(MasteryPolicy.isStruggling(second.word))
        assertEquals(MasteryBadge.MASTERED, MasteryPolicy.badgeFor(second.word))

        // Further correct answers stay mastered and do not re-report "newly mastered".
        val third = MasteryPolicy.applyAttempt(second.word, true, true, now = 4_000L)
        assertFalse(third.becameMastered)
        assertFalse(third.requeue)
        assertTrue(MasteryPolicy.isMastered(third.word))
    }

    @Test
    fun wrongMeaning_marksNeedsReviewIncrementsErrorsAndRequeues() {
        val outcome = MasteryPolicy.applyAttempt(
            word = testWord(id = 1L),
            meaningCorrect = false,
            spellingCorrect = true,
            now = 2_000L,
        )

        assertTrue(outcome.requeue)
        assertFalse(outcome.becameMastered)
        assertEquals(1, outcome.errorDelta)
        assertEquals(MasteryPolicy.LEVEL_LEARNING, outcome.word.masteryLevel)
        assertEquals(0, outcome.word.correctStreak)
        assertEquals(1, outcome.word.errorCount)
        assertEquals(1, outcome.word.quizAttempts)
        assertTrue(outcome.word.needsReview)
        assertTrue(MasteryPolicy.isStruggling(outcome.word))
        assertEquals(MasteryBadge.NEEDS_REVIEW, MasteryPolicy.badgeFor(outcome.word))
    }

    @Test
    fun wrongSpelling_marksNeedsReviewIncrementsErrorsAndRequeues() {
        val outcome = MasteryPolicy.applyAttempt(
            word = testWord(id = 1L),
            meaningCorrect = true,
            spellingCorrect = false,
            now = 2_000L,
        )

        assertTrue(outcome.requeue)
        assertEquals(1, outcome.errorDelta)
        assertEquals(1, outcome.word.errorCount)
        assertEquals(0, outcome.word.correctStreak)
        assertEquals(MasteryPolicy.LEVEL_LEARNING, outcome.word.masteryLevel)
        assertTrue(outcome.word.needsReview)
        assertTrue(MasteryPolicy.isStruggling(outcome.word))
    }

    @Test
    fun bothStepsWrong_countsTwoErrorsButRequeuesOnlyOnce() {
        val outcome = MasteryPolicy.applyAttempt(
            word = testWord(id = 1L, errorCount = 2),
            meaningCorrect = false,
            spellingCorrect = false,
            now = 2_000L,
        )

        assertTrue(outcome.requeue)
        assertEquals(2, outcome.errorDelta)
        assertEquals(4, outcome.word.errorCount)
        assertEquals(1, outcome.word.quizAttempts)
    }

    @Test
    fun mistakeResetsStreak_andNeedsTwoNewConsecutiveCorrectAttempts() {
        val firstCorrect = MasteryPolicy.applyAttempt(testWord(id = 1L), true, true, 2_000L).word
        val wrong = MasteryPolicy.applyAttempt(firstCorrect, meaningCorrect = false, spellingCorrect = true, now = 3_000L)

        assertTrue(wrong.requeue)
        assertEquals(0, wrong.word.correctStreak)
        assertEquals(MasteryPolicy.LEVEL_LEARNING, wrong.word.masteryLevel)
        assertEquals(1, wrong.word.errorCount)
        assertTrue(wrong.word.needsReview)

        // One correct answer after a mistake is not enough to master or leave the review queue.
        val recoveryOne = MasteryPolicy.applyAttempt(wrong.word, true, true, 4_000L)
        assertFalse(recoveryOne.requeue)
        assertFalse(recoveryOne.becameMastered)
        assertEquals(1, recoveryOne.word.correctStreak)
        assertEquals(MasteryPolicy.LEVEL_ALMOST, recoveryOne.word.masteryLevel)
        assertTrue(recoveryOne.word.needsReview)
        assertTrue(MasteryPolicy.isStruggling(recoveryOne.word))

        // The second consecutive correct attempt completes mastery.
        val recoveryTwo = MasteryPolicy.applyAttempt(recoveryOne.word, true, true, 5_000L)
        assertFalse(recoveryTwo.requeue)
        assertTrue(recoveryTwo.becameMastered)
        assertEquals(2, recoveryTwo.word.correctStreak)
        assertEquals(MasteryPolicy.LEVEL_MASTERED, recoveryTwo.word.masteryLevel)
        assertFalse(recoveryTwo.word.needsReview)
        assertFalse(MasteryPolicy.isStruggling(recoveryTwo.word))
    }

    @Test
    fun masteredWord_losesMasteryAfterMistakeAndMustRecoverTwice() {
        val mastered = testWord(
            id = 1L,
            masteryLevel = MasteryPolicy.LEVEL_MASTERED,
            errorCount = 1,
            correctStreak = 2,
            quizAttempts = 3,
            needsReview = false,
        )

        val slipped = MasteryPolicy.applyAttempt(mastered, meaningCorrect = true, spellingCorrect = false, now = 2_000L)
        assertTrue(slipped.requeue)
        assertFalse(slipped.becameMastered)
        assertEquals(MasteryPolicy.LEVEL_LEARNING, slipped.word.masteryLevel)
        assertEquals(0, slipped.word.correctStreak)
        assertEquals(2, slipped.word.errorCount)
        assertTrue(slipped.word.needsReview)
        assertTrue(MasteryPolicy.isStruggling(slipped.word))

        val recoveryOne = MasteryPolicy.applyAttempt(slipped.word, true, true, 3_000L)
        assertFalse(recoveryOne.becameMastered)
        assertTrue(recoveryOne.word.needsReview)
        assertTrue(MasteryPolicy.isStruggling(recoveryOne.word))

        val recoveryTwo = MasteryPolicy.applyAttempt(recoveryOne.word, true, true, 4_000L)
        assertTrue(recoveryTwo.becameMastered)
        assertFalse(recoveryTwo.word.needsReview)
        assertTrue(MasteryPolicy.isMastered(recoveryTwo.word))
    }

    @Test
    fun quizSessionQueue_requeuesWrongWordAtTheEndOfTheSession() {
        val a = testWord(id = 1L, word = "Hund", createdAt = 1L)
        val b = testWord(id = 2L, word = "Katze", translationArabic = "قطة", createdAt = 2L)
        val c = testWord(id = 3L, word = "Buch", translationArabic = "كتاب", createdAt = 3L)
        val queue = QuizSessionQueue(listOf(a, b, c))

        assertEquals(listOf(1L, 2L, 3L), queue.snapshot().map { it.word.id })
        assertEquals(3, queue.size)

        val first = queue.popAndMaybeRequeue(requeue = true)!!
        assertEquals(1L, first.word.id)
        assertEquals(0, first.requeueDepth)
        // Wrong word goes to the back, so the rest of the session comes first.
        assertEquals(listOf(2L, 3L, 1L), queue.snapshot().map { it.word.id })

        val second = queue.popAndMaybeRequeue(requeue = false)!!
        assertEquals(2L, second.word.id)
        assertEquals(listOf(3L, 1L), queue.snapshot().map { it.word.id })

        val third = queue.popAndMaybeRequeue(requeue = true)!!
        assertEquals(3L, third.word.id)
        assertEquals(listOf(1L, 3L), queue.snapshot().map { it.word.id })
        assertEquals(1, queue.snapshot().first().requeueDepth)

        val tokens = mutableSetOf(first.token, second.token, third.token)
        val requeuedFirst = queue.popAndMaybeRequeue(requeue = false)!!
        assertEquals(1L, requeuedFirst.word.id)
        assertEquals(1, requeuedFirst.requeueDepth)
        tokens += requeuedFirst.token

        val requeuedSecond = queue.popAndMaybeRequeue(requeue = false)!!
        assertEquals(3L, requeuedSecond.word.id)
        assertEquals(1, requeuedSecond.requeueDepth)
        tokens += requeuedSecond.token

        assertEquals(5, tokens.size)
        assertNull(queue.current())
        assertEquals(0, queue.size)
        assertNull(queue.popAndMaybeRequeue(requeue = true))
    }

    @Test
    fun wrongWordThatStaysWrong_isRequeuedAgainUntilAnsweredCorrectly() {
        val queue = QuizSessionQueue(listOf(testWord(id = 7L, word = "Hund")))
        val first = queue.popAndMaybeRequeue(requeue = true)!!
        assertEquals(0, first.requeueDepth)
        assertEquals(listOf(7L), queue.snapshot().map { it.word.id })

        val second = queue.popAndMaybeRequeue(requeue = true)!!
        assertEquals(1, second.requeueDepth)
        assertEquals(listOf(7L), queue.snapshot().map { it.word.id })
        assertEquals(1, queue.size)

        val third = queue.popAndMaybeRequeue(requeue = false)!!
        assertEquals(2, third.requeueDepth)
        assertNull(queue.current())
    }

    @Test
    fun repository_prioritizesWrongWordsUntilTwoConsecutiveCorrectAnswers() = runTest {
        val store = FakeVocabularyStore()
        val repository = VocabRepository(store)
        val hund = repository.saveSearch("Hund", "de", "كلب", now = 1_000L).word
        val katze = repository.saveSearch("Katze", "de", "قطة", now = 1_100L).word

        // New words start in creation order.
        assertEquals(listOf(hund.id, katze.id), repository.getWordsForQuiz(QuizFilter.SMART).map { it.id })

        // Hund is missed: it becomes a struggling word and is prioritized in future smart quizzes.
        val wrong = repository.recordQuizAttempt(hund.id, meaningCorrect = false, spellingCorrect = true, now = 2_000L)!!
        assertTrue(wrong.requeue)
        assertEquals(listOf(hund.id, katze.id), repository.getWordsForQuiz(QuizFilter.SMART).map { it.id })
        assertEquals(listOf(hund.id), repository.getWordsForQuiz(QuizFilter.WRONG).map { it.id })

        // First recovery: still struggling, still first, still in the wrong-words quiz.
        val recoveryOne = repository.recordQuizAttempt(hund.id, true, true, now = 3_000L)!!
        assertFalse(recoveryOne.requeue)
        assertFalse(recoveryOne.becameMastered)
        assertTrue(recoveryOne.word.needsReview)
        assertTrue(MasteryPolicy.isStruggling(recoveryOne.word))
        assertEquals(listOf(hund.id, katze.id), repository.getWordsForQuiz(QuizFilter.SMART).map { it.id })
        assertEquals(listOf(hund.id), repository.getWordsForQuiz(QuizFilter.WRONG).map { it.id })

        // Second consecutive correct answer: mastered, gone from wrong-words and smart queues.
        val recoveryTwo = repository.recordQuizAttempt(hund.id, true, true, now = 4_000L)!!
        assertTrue(recoveryTwo.becameMastered)
        assertFalse(recoveryTwo.word.needsReview)
        assertFalse(MasteryPolicy.isStruggling(recoveryTwo.word))
        assertTrue(repository.getWordsForQuiz(QuizFilter.WRONG).isEmpty())
        assertEquals(listOf(katze.id), repository.getWordsForQuiz(QuizFilter.SMART).map { it.id })
        // All-history still contains the mastered word, ordered after the unfinished one.
        assertEquals(listOf(katze.id, hund.id), repository.getWordsForQuiz(QuizFilter.ALL).map { it.id })
    }
}
