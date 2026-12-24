package com.benkhelifafarouk.vocabsnap.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabDao {
    @Query("SELECT * FROM vocab_words ORDER BY lastSearchedAt DESC, id DESC")
    fun observeAll(): Flow<List<VocabWordEntity>>

    @Query("SELECT * FROM vocab_words ORDER BY lastSearchedAt DESC, id DESC")
    suspend fun getAll(): List<VocabWordEntity>

    @Query(
        "SELECT * FROM vocab_words WHERE normalizedWord = :normalizedWord " +
            "AND sourceLanguage = :sourceLanguage LIMIT 1",
    )
    suspend fun findByKey(normalizedWord: String, sourceLanguage: String): VocabWordEntity?

    @Query("SELECT * FROM vocab_words WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VocabWordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(word: VocabWordEntity): Long

    @Update
    suspend fun update(word: VocabWordEntity)

    @Query("DELETE FROM vocab_words WHERE id = :id")
    suspend fun deleteById(id: Long)
}
