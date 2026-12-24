package com.benkhelifafarouk.vocabsnap.data

import com.benkhelifafarouk.vocabsnap.data.local.VocabDao
import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import kotlinx.coroutines.flow.Flow

/**
 * Storage boundary for saved words. Room implements it in production; unit tests use
 * a small in-memory fake, which keeps repository logic testable on the JVM.
 */
interface VocabularyStore {
    fun observeAll(): Flow<List<VocabWordEntity>>
    suspend fun getAll(): List<VocabWordEntity>
    suspend fun findByKey(normalizedWord: String, sourceLanguage: String): VocabWordEntity?
    suspend fun getById(id: Long): VocabWordEntity?
    suspend fun insert(word: VocabWordEntity): Long
    suspend fun update(word: VocabWordEntity)
    suspend fun deleteById(id: Long)
}

class RoomVocabularyStore(private val dao: VocabDao) : VocabularyStore {
    override fun observeAll(): Flow<List<VocabWordEntity>> = dao.observeAll()
    override suspend fun getAll(): List<VocabWordEntity> = dao.getAll()
    override suspend fun findByKey(normalizedWord: String, sourceLanguage: String): VocabWordEntity? =
        dao.findByKey(normalizedWord, sourceLanguage)

    override suspend fun getById(id: Long): VocabWordEntity? = dao.getById(id)
    override suspend fun insert(word: VocabWordEntity): Long = dao.insert(word)
    override suspend fun update(word: VocabWordEntity) = dao.update(word)
    override suspend fun deleteById(id: Long) = dao.deleteById(id)
}
