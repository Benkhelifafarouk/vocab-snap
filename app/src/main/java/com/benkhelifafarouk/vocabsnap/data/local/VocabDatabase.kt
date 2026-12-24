package com.benkhelifafarouk.vocabsnap.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [VocabWordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class VocabDatabase : RoomDatabase() {
    abstract fun vocabDao(): VocabDao

    companion object {
        @Volatile
        private var instance: VocabDatabase? = null

        fun getInstance(context: Context): VocabDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VocabDatabase::class.java,
                    "vocab_snap.db",
                ).build().also { instance = it }
            }
    }
}
