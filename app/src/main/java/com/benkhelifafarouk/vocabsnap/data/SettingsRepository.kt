package com.benkhelifafarouk.vocabsnap.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.QuizPromptPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

data class UserSettings(
    val languageTag: String = Languages.ENGLISH,
    val quizThreshold: Int = QuizPromptPolicy.DEFAULT_THRESHOLD,
    val promptedUnquizzedCount: Int = 0,
)

private val Context.vocabSnapDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vocab_snap_settings",
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val appLanguage = stringPreferencesKey("app_language")
        val quizThreshold = intPreferencesKey("quiz_threshold")
        val promptedUnquizzedCount = intPreferencesKey("prompted_unquizzed_count")
    }

    val settings: Flow<UserSettings> = context.vocabSnapDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            UserSettings(
                languageTag = Languages.normalizeUiLanguage(preferences[Keys.appLanguage]),
                quizThreshold = QuizPromptPolicy.normalizeThreshold(
                    preferences[Keys.quizThreshold] ?: QuizPromptPolicy.DEFAULT_THRESHOLD,
                ),
                promptedUnquizzedCount = (preferences[Keys.promptedUnquizzedCount] ?: 0)
                    .coerceAtLeast(0),
            )
        }
        .distinctUntilChanged()

    suspend fun setLanguage(languageTag: String) {
        val safeTag = Languages.normalizeUiLanguage(languageTag)
        context.vocabSnapDataStore.edit { preferences ->
            preferences[Keys.appLanguage] = safeTag
        }
    }

    /** Changing the threshold starts a fresh prompt batch for the new threshold. */
    suspend fun setQuizThreshold(value: Int) {
        val safeValue = QuizPromptPolicy.normalizeThreshold(value)
        context.vocabSnapDataStore.edit { preferences ->
            preferences[Keys.quizThreshold] = safeValue
            preferences[Keys.promptedUnquizzedCount] = 0
        }
    }

    suspend fun setPromptedUnquizzedCount(count: Int) {
        val safeCount = count.coerceAtLeast(0)
        context.vocabSnapDataStore.edit { preferences ->
            preferences[Keys.promptedUnquizzedCount] = safeCount
        }
    }
}
