package com.benkhelifafarouk.vocabsnap.domain

import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity

enum class MasteryBadge {
    NEW,
    LEARNING,
    NEEDS_REVIEW,
    ALMOST,
    MASTERED,
}

data class AttemptOutcome(
    val word: VocabWordEntity,
    val requeue: Boolean,
    val becameMastered: Boolean,
    val errorDelta: Int,
)

/**
 * Single source of truth for mastery progression.
 *
 * A full quiz attempt (meaning + spelling) is either completely correct or not.
 * - Correct attempt: streak + 1. Two consecutive correct attempts => Mastered.
 * - Wrong attempt: streak resets to 0, the word is marked Needs Review, each wrong
 *   step adds one to errorCount, and the word is re-queued at the end of the session.
 */
object MasteryPolicy {
    const val LEVEL_NEW = 0
    const val LEVEL_LEARNING = 1
    const val LEVEL_ALMOST = 2
    const val LEVEL_MASTERED = 3
    const val MASTERED_STREAK = 2

    fun isNew(word: VocabWordEntity): Boolean = word.quizAttempts == 0

    fun isMastered(word: VocabWordEntity): Boolean = word.masteryLevel >= LEVEL_MASTERED

    fun isStruggling(word: VocabWordEntity): Boolean = word.errorCount > 0 && !isMastered(word)

    fun badgeFor(word: VocabWordEntity): MasteryBadge = when {
        isMastered(word) -> MasteryBadge.MASTERED
        isNew(word) -> MasteryBadge.NEW
        word.needsReview -> MasteryBadge.NEEDS_REVIEW
        word.correctStreak > 0 -> MasteryBadge.ALMOST
        else -> MasteryBadge.LEARNING
    }

    fun applyAttempt(
        word: VocabWordEntity,
        meaningCorrect: Boolean,
        spellingCorrect: Boolean,
        now: Long,
    ): AttemptOutcome {
        val fullyCorrect = meaningCorrect && spellingCorrect
        return if (fullyCorrect) {
            val newStreak = word.correctStreak + 1
            val newLevel = if (newStreak >= MASTERED_STREAK) {
                LEVEL_MASTERED
            } else {
                maxOf(word.masteryLevel, LEVEL_ALMOST).coerceAtMost(LEVEL_MASTERED)
            }
            val updated = word.copy(
                masteryLevel = newLevel,
                correctStreak = newStreak,
                quizAttempts = word.quizAttempts + 1,
                lastQuizzedAt = now,
                needsReview = if (newLevel >= LEVEL_MASTERED) false else word.needsReview,
            )
            AttemptOutcome(
                word = updated,
                requeue = false,
                becameMastered = newLevel >= LEVEL_MASTERED && word.masteryLevel < LEVEL_MASTERED,
                errorDelta = 0,
            )
        } else {
            val errors = (if (meaningCorrect) 0 else 1) + (if (spellingCorrect) 0 else 1)
            val updated = word.copy(
                masteryLevel = LEVEL_LEARNING,
                correctStreak = 0,
                errorCount = word.errorCount + errors,
                quizAttempts = word.quizAttempts + 1,
                lastQuizzedAt = now,
                needsReview = true,
            )
            AttemptOutcome(
                word = updated,
                requeue = true,
                becameMastered = false,
                errorDelta = errors,
            )
        }
    }
}
