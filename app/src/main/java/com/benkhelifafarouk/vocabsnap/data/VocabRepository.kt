package com.benkhelifafarouk.vocabsnap.data

import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import com.benkhelifafarouk.vocabsnap.domain.AttemptOutcome
import com.benkhelifafarouk.vocabsnap.domain.MasteryPolicy
import com.benkhelifafarouk.vocabsnap.domain.QuizFilter
import com.benkhelifafarouk.vocabsnap.domain.QuizQueueBuilder
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer
import kotlinx.coroutines.flow.Flow

data class SaveSearchResult(
    val word: VocabWordEntity,
    val isNew: Boolean,
)

/**
 * Owns every mutation of vocabulary history: auto-save de-duplication, starring,
 * deleting, and quiz attempts. No Android types here, so it is JVM unit-testable.
 */
class VocabRepository(private val store: VocabularyStore) {

    fun observeWords(): Flow<List<VocabWordEntity>> = store.observeAll()

    suspend fun getAllWords(): List<VocabWordEntity> = store.getAll()

    suspend fun getWord(id: Long): VocabWordEntity? = store.getById(id)

    /**
     * Auto-saves a searched word. Repeating a search (same normalized word + source
     * language, case/whitespace-insensitive) increments searchCount and refreshes the
     * timestamp/translation while preserving stars, mastery, streak, and error history.
     */
    suspend fun saveSearch(
        rawWord: String,
        sourceLanguage: String,
        translationArabic: String,
        now: Long,
    ): SaveSearchResult {
        val displayWord = TextNormalizer.cleanQuery(rawWord).ifEmpty { rawWord.trim() }
        val key = TextNormalizer.wordKey(displayWord)
        val translation = translationArabic.trim()
        val existing = store.findByKey(key, sourceLanguage)

        return if (existing != null) {
            val updated = existing.copy(
                word = displayWord,
                translationArabic = translation,
                lastSearchedAt = maxOf(now, existing.lastSearchedAt),
                searchCount = existing.searchCount + 1,
            )
            store.update(updated)
            SaveSearchResult(word = updated, isNew = false)
        } else {
            val created = VocabWordEntity(
                word = displayWord,
                normalizedWord = key,
                translationArabic = translation,
                sourceLanguage = sourceLanguage,
                createdAt = now,
                lastSearchedAt = now,
                searchCount = 1,
            )
            val id = store.insert(created)
            SaveSearchResult(word = created.copy(id = id), isNew = true)
        }
    }

    suspend fun recordQuizAttempt(
        wordId: Long,
        meaningCorrect: Boolean,
        spellingCorrect: Boolean,
        now: Long,
    ): AttemptOutcome? {
        val word = store.getById(wordId) ?: return null
        val outcome = MasteryPolicy.applyAttempt(
            word = word,
            meaningCorrect = meaningCorrect,
            spellingCorrect = spellingCorrect,
            now = now,
        )
        store.update(outcome.word)
        return outcome
    }

    suspend fun toggleStar(wordId: Long): Boolean {
        val word = store.getById(wordId) ?: return false
        val newValue = !word.starred
        store.update(word.copy(starred = newValue))
        return newValue
    }

    suspend fun deleteWord(wordId: Long) {
        store.deleteById(wordId)
    }

    suspend fun getWordsForQuiz(filter: QuizFilter): List<VocabWordEntity> =
        QuizQueueBuilder.build(store.getAll(), filter)
}
