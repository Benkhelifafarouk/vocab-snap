package com.benkhelifafarouk.vocabsnap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.benkhelifafarouk.vocabsnap.AppContainer
import com.benkhelifafarouk.vocabsnap.data.SettingsRepository
import com.benkhelifafarouk.vocabsnap.data.UserSettings
import com.benkhelifafarouk.vocabsnap.data.VocabRepository
import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import com.benkhelifafarouk.vocabsnap.data.translation.ExampleSentence
import com.benkhelifafarouk.vocabsnap.data.translation.NounInfo
import com.benkhelifafarouk.vocabsnap.data.translation.PartOfSpeech
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationFailureReason
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationProvider
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationRepository
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationResult
import com.benkhelifafarouk.vocabsnap.domain.HistoryStats
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.QuizPromptPolicy
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer
import com.benkhelifafarouk.vocabsnap.domain.toHistoryStats
import com.benkhelifafarouk.vocabsnap.ui.tts.SpeakRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TranslateResultUi(
    val eventId: Long,
    val word: String,
    val normalizedWord: String,
    val translationArabic: String,
    val sourceLanguage: String,
    val provider: TranslationProvider,
    val partOfSpeech: PartOfSpeech,
    val noun: NounInfo?,
    val examples: List<ExampleSentence>,
    val synonyms: List<String>,
    val alternatives: List<String>,
    val nuance: String?,
    val isNew: Boolean,
    val searchCount: Int,
    val savedWordId: Long,
)

data class TranslateUiState(
    val sourceLanguage: String = Languages.DEFAULT_SOURCE,
    val query: String = "",
    val isLoading: Boolean = false,
    val result: TranslateResultUi? = null,
    val error: TranslationFailureReason? = null,
)

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val words: List<VocabWordEntity> = emptyList(),
    val stats: HistoryStats = HistoryStats.EMPTY,
    val translate: TranslateUiState = TranslateUiState(),
    val showQuizPromptDialog: Boolean = false,
)

class MainViewModel(
    private val vocabRepository: VocabRepository,
    private val translationRepository: TranslationRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _translateState = MutableStateFlow(TranslateUiState())
    private val _showQuizPromptDialog = MutableStateFlow(false)
    private var eventCounter = 0L

    private val _speakEvents = Channel<SpeakRequest>(capacity = Channel.BUFFERED)
    val speakEvents: Flow<SpeakRequest> = _speakEvents.receiveAsFlow()

    /** Null until DataStore has emitted the persisted language/theme-relevant settings. */
    val uiState: StateFlow<MainUiState?> = combine(
        settingsRepository.settings,
        vocabRepository.observeWords(),
        _translateState,
        _showQuizPromptDialog,
    ) { settings, words, translate, showDialog ->
        MainUiState(
            settings = settings,
            words = words,
            stats = words.toHistoryStats(),
            translate = translate,
            showQuizPromptDialog = showDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    init {
        viewModelScope.launch {
            combine(
                settingsRepository.settings,
                vocabRepository.observeWords(),
            ) { settings, words -> settings to words.toHistoryStats() }
                .distinctUntilChanged()
                .collect { (settings, stats) ->
                    when {
                        QuizPromptPolicy.shouldPrompt(
                            unquizzedCount = stats.unquizzedCount,
                            threshold = settings.quizThreshold,
                            lastPromptedCount = settings.promptedUnquizzedCount,
                        ) -> {
                            _showQuizPromptDialog.value = true
                            settingsRepository.setPromptedUnquizzedCount(stats.unquizzedCount)
                        }

                        QuizPromptPolicy.shouldReset(
                            unquizzedCount = stats.unquizzedCount,
                            threshold = settings.quizThreshold,
                            lastPromptedCount = settings.promptedUnquizzedCount,
                        ) -> {
                            settingsRepository.setPromptedUnquizzedCount(0)
                        }
                    }
                }
        }
    }

    fun onQueryChange(value: String) {
        _translateState.update { it.copy(query = value, result = null, error = null) }
    }

    fun onSourceLanguageChange(language: String) {
        if (!Languages.isSupportedSource(language)) return
        _translateState.update {
            if (it.isLoading) it else it.copy(sourceLanguage = language, result = null, error = null)
        }
    }

    /** Quick German ↔ English toggle between the source chip and the Arabic target. */
    fun swapSourceLanguage() {
        val current = _translateState.value
        if (current.isLoading) return
        val next = if (current.sourceLanguage == Languages.GERMAN) Languages.ENGLISH else Languages.GERMAN
        _translateState.update { it.copy(sourceLanguage = next, result = null, error = null) }
    }

    fun translate() {
        val current = _translateState.value
        if (current.isLoading) return
        val cleaned = TextNormalizer.cleanQuery(current.query)
        if (cleaned.isEmpty()) {
            _translateState.update {
                it.copy(error = TranslationFailureReason.EMPTY_INPUT, result = null)
            }
            return
        }
        val sourceLanguage = current.sourceLanguage
        _translateState.update { it.copy(isLoading = true, result = null, error = null) }

        viewModelScope.launch {
            val translation = try {
                translationRepository.translate(cleaned, sourceLanguage, Languages.TARGET)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                TranslationResult.Unavailable(TranslationFailureReason.UNKNOWN)
            }

            when (translation) {
                is TranslationResult.Unavailable -> {
                    _translateState.update {
                        it.copy(isLoading = false, result = null, error = translation.reason)
                    }
                }

                is TranslationResult.Success -> {
                    try {
                        val saved = vocabRepository.saveSearch(
                            rawWord = cleaned,
                            sourceLanguage = sourceLanguage,
                            translationArabic = translation.translatedText,
                            now = System.currentTimeMillis(),
                        )
                        val entry = translation.entry
                        val result = TranslateResultUi(
                            eventId = ++eventCounter,
                            word = saved.word.word,
                            normalizedWord = saved.word.normalizedWord,
                            translationArabic = saved.word.translationArabic,
                            sourceLanguage = sourceLanguage,
                            provider = translation.provider,
                            partOfSpeech = entry.partOfSpeech,
                            noun = entry.noun,
                            examples = entry.examples,
                            synonyms = entry.synonyms,
                            alternatives = entry.alternatives,
                            nuance = entry.nuance,
                            isNew = saved.isNew,
                            searchCount = saved.word.searchCount,
                            savedWordId = saved.word.id,
                        )
                        _translateState.update {
                            it.copy(isLoading = false, result = result, error = null)
                        }
                        _speakEvents.trySend(
                            SpeakRequest(
                                text = saved.word.word,
                                languageTag = sourceLanguage,
                                slow = false,
                            ),
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        _translateState.update {
                            it.copy(
                                isLoading = false,
                                result = null,
                                error = TranslationFailureReason.UNKNOWN,
                            )
                        }
                    }
                }
            }
        }
    }

    fun dismissQuizPrompt() {
        _showQuizPromptDialog.value = false
    }

    /** Call right before navigating to a quiz so the prompt does not re-open mid-session. */
    fun onQuizStarted() {
        _showQuizPromptDialog.value = false
        val count = uiState.value?.stats?.unquizzedCount ?: 0
        viewModelScope.launch {
            settingsRepository.setPromptedUnquizzedCount(count)
        }
    }

    fun setLanguage(languageTag: String) {
        viewModelScope.launch { settingsRepository.setLanguage(languageTag) }
    }

    fun setQuizThreshold(value: Int) {
        viewModelScope.launch { settingsRepository.setQuizThreshold(value) }
    }

    fun toggleStar(wordId: Long) {
        viewModelScope.launch { vocabRepository.toggleStar(wordId) }
    }

    fun deleteWord(wordId: Long) {
        viewModelScope.launch { vocabRepository.deleteWord(wordId) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(
                    vocabRepository = container.vocabRepository,
                    translationRepository = container.translationRepository,
                    settingsRepository = container.settingsRepository,
                )
            }
        }
    }
}
