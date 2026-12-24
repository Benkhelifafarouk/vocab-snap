package com.benkhelifafarouk.vocabsnap.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One saved vocabulary word.
 *
 * `normalizedWord` + `sourceLanguage` is unique, so searching "Hund" twice updates the
 * same row (search count + last searched) instead of creating duplicates.
 */
@Entity(
    tableName = "vocab_words",
    indices = [
        Index(value = ["normalizedWord", "sourceLanguage"], unique = true),
    ],
)
data class VocabWordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val word: String,
    val normalizedWord: String,
    val translationArabic: String,
    val sourceLanguage: String,
    val createdAt: Long,
    val lastSearchedAt: Long,
    val searchCount: Int = 1,
    val masteryLevel: Int = 0,
    val errorCount: Int = 0,
    val correctStreak: Int = 0,
    val quizAttempts: Int = 0,
    val lastQuizzedAt: Long? = null,
    val starred: Boolean = false,
    val needsReview: Boolean = false,
)
