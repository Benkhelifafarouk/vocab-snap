package com.benkhelifafarouk.vocabsnap

import android.app.Application
import android.content.Context
import com.benkhelifafarouk.vocabsnap.data.RoomVocabularyStore
import com.benkhelifafarouk.vocabsnap.data.SettingsRepository
import com.benkhelifafarouk.vocabsnap.data.VocabRepository
import com.benkhelifafarouk.vocabsnap.data.local.VocabDatabase
import com.benkhelifafarouk.vocabsnap.data.translation.DefaultTranslationRepository
import com.benkhelifafarouk.vocabsnap.data.translation.MlKitTranslationFallback
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationRepository

/** Manual dependency graph; intentionally tiny for the MVP. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: VocabDatabase by lazy { VocabDatabase.getInstance(appContext) }

    val vocabRepository: VocabRepository by lazy {
        VocabRepository(RoomVocabularyStore(database.vocabDao()))
    }

    val translationRepository: TranslationRepository by lazy {
        DefaultTranslationRepository(fallback = MlKitTranslationFallback())
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }
}

class VocabSnapApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
