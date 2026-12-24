package com.benkhelifafarouk.vocabsnap

import com.benkhelifafarouk.vocabsnap.data.VocabularyStore
import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory VocabularyStore used by JVM tests instead of Room. */
class FakeVocabularyStore : VocabularyStore {
    private val items = mutableListOf<VocabWordEntity>()
    private val flow = MutableStateFlow<List<VocabWordEntity>>(emptyList())
    private var nextId = 1L

    private fun sorted(list: List<VocabWordEntity>): List<VocabWordEntity> =
        list.sortedWith(
            compareByDescending<VocabWordEntity> { it.lastSearchedAt }
                .thenByDescending { it.id },
        )

    private fun publish() {
        flow.value = sorted(items.toList())
    }

    override fun observeAll(): Flow<List<VocabWordEntity>> = flow

    override suspend fun getAll(): List<VocabWordEntity> = sorted(items.toList())

    override suspend fun findByKey(normalizedWord: String, sourceLanguage: String): VocabWordEntity? =
        items.firstOrNull {
            it.normalizedWord == normalizedWord && it.sourceLanguage == sourceLanguage
        }

    override suspend fun getById(id: Long): VocabWordEntity? = items.firstOrNull { it.id == id }

    override suspend fun insert(word: VocabWordEntity): Long {
        val id = nextId++
        items += word.copy(id = id)
        publish()
        return id
    }

    override suspend fun update(word: VocabWordEntity) {
        val index = items.indexOfFirst { it.id == word.id }
        if (index >= 0) {
            items[index] = word
            publish()
        }
    }

    override suspend fun deleteById(id: Long) {
        items.removeAll { it.id == id }
        publish()
    }
}

fun testWord(
    id: Long = 0L,
    word: String = "Hund",
    translationArabic: String = "كلب",
    sourceLanguage: String = "de",
    createdAt: Long = 1_000L,
    lastSearchedAt: Long = createdAt,
    searchCount: Int = 1,
    masteryLevel: Int = 0,
    errorCount: Int = 0,
    correctStreak: Int = 0,
    quizAttempts: Int = 0,
    lastQuizzedAt: Long? = null,
    starred: Boolean = false,
    needsReview: Boolean = false,
): VocabWordEntity = VocabWordEntity(
    id = id,
    word = word,
    normalizedWord = word.trim().lowercase(),
    translationArabic = translationArabic,
    sourceLanguage = sourceLanguage,
    createdAt = createdAt,
    lastSearchedAt = lastSearchedAt,
    searchCount = searchCount,
    masteryLevel = masteryLevel,
    errorCount = errorCount,
    correctStreak = correctStreak,
    quizAttempts = quizAttempts,
    lastQuizzedAt = lastQuizzedAt,
    starred = starred,
    needsReview = needsReview,
)
