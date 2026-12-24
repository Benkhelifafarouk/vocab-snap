package com.benkhelifafarouk.vocabsnap.domain

import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity

enum class QuizFilter(val route: String) {
    SMART("smart"),
    ALL("all"),
    NEW("new"),
    WRONG("wrong");

    companion object {
        fun fromRoute(route: String?): QuizFilter =
            entries.firstOrNull { it.route == route?.lowercase() } ?: SMART
    }
}

/**
 * Decides which words enter a quiz and in what order.
 * Struggling words always come first, followed by words that are one correct answer
 * away from mastery, then brand-new words. Mastered words come last (All history only).
 */
object QuizQueueBuilder {
    /** Single-word practice launched from the translation result card. */
    fun buildSingle(words: List<VocabWordEntity>, wordId: Long): List<VocabWordEntity> =
        words.filter { it.id == wordId }

    fun build(words: List<VocabWordEntity>, filter: QuizFilter): List<VocabWordEntity> = when (filter) {
        QuizFilter.SMART -> words
            .filter { !MasteryPolicy.isMastered(it) }
            .sortedWith(smartComparator)

        QuizFilter.ALL -> words.sortedWith(smartComparator)

        QuizFilter.NEW -> words
            .filter { MasteryPolicy.isNew(it) }
            .sortedBy { it.createdAt }

        QuizFilter.WRONG -> words
            .filter { MasteryPolicy.isStruggling(it) }
            .sortedWith(
                compareByDescending<VocabWordEntity> { it.errorCount }
                    .thenBy { it.createdAt },
            )
    }

    private val smartComparator: Comparator<VocabWordEntity> =
        compareBy<VocabWordEntity> { priority(it) }
            .thenByDescending { if (MasteryPolicy.isStruggling(it)) it.errorCount else 0 }
            .thenBy { it.createdAt }

    private fun priority(word: VocabWordEntity): Int = when {
        MasteryPolicy.isStruggling(word) -> 0
        MasteryPolicy.isMastered(word) -> 3
        MasteryPolicy.isNew(word) -> 2
        else -> 1
    }
}

data class QuizQueueItem(
    val token: Long,
    val word: VocabWordEntity,
    val requeueDepth: Int = 0,
)

/**
 * In-memory queue for one quiz session. A wrong word is popped from the front and
 * appended to the back, so it comes back after the rest of the current session.
 */
class QuizSessionQueue(
    initialWords: List<VocabWordEntity>,
    startToken: Long = 1L,
) {
    private val items = ArrayDeque<QuizQueueItem>()
    private var nextToken: Long = startToken

    init {
        initialWords.forEach { word ->
            items.addLast(QuizQueueItem(token = nextToken++, word = word))
        }
    }

    val size: Int get() = items.size

    fun current(): QuizQueueItem? = items.firstOrNull()

    fun snapshot(): List<QuizQueueItem> = items.toList()

    fun popAndMaybeRequeue(requeue: Boolean): QuizQueueItem? {
        val current = items.removeFirstOrNull() ?: return null
        if (requeue) {
            items.addLast(
                current.copy(
                    token = nextToken++,
                    requeueDepth = current.requeueDepth + 1,
                ),
            )
        }
        return current
    }
}
