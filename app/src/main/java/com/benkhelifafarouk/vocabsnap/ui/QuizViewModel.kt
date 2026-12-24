package com.benkhelifafarouk.vocabsnap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.benkhelifafarouk.vocabsnap.data.SettingsRepository
import com.benkhelifafarouk.vocabsnap.data.VocabRepository
import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import com.benkhelifafarouk.vocabsnap.data.translation.OfflineDictionary
import com.benkhelifafarouk.vocabsnap.domain.QuizFilter
import com.benkhelifafarouk.vocabsnap.domain.QuizOptionBuilder
import com.benkhelifafarouk.vocabsnap.domain.QuizQueueBuilder
import com.benkhelifafarouk.vocabsnap.domain.QuizQueueItem
import com.benkhelifafarouk.vocabsnap.domain.QuizSessionQueue
import com.benkhelifafarouk.vocabsnap.domain.SpellingChecker
import com.benkhelifafarouk.vocabsnap.domain.SpellingResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuizStep {
    LEARN,
    MEANING,
    SPELLING,
}

enum class QuizStatus {
    LOADING,
    ACTIVE,
    EMPTY,
    COMPLETE,
}

enum class QuizError {
    SAVE_FAILED,
}

data class QuizUiState(
    val status: QuizStatus = QuizStatus.LOADING,
    val filter: QuizFilter = QuizFilter.SMART,
    val item: QuizQueueItem? = null,
    val step: QuizStep = QuizStep.LEARN,
    val options: List<String> = emptyList(),
    val selectedOption: String? = null,
    val meaningCorrect: Boolean? = null,
    val spellingInput: String = "",
    val spellingResult: SpellingResult? = null,
    val answeredCount: Int = 0,
    val queueSize: Int = 0,
    val requeuedCount: Int = 0,
    val masteredCount: Int = 0,
    val firstTryCorrectCount: Int = 0,
    val hadMistakes: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: QuizError? = null,
) {
    val position: Int get() = answeredCount + 1
    val totalInRun: Int get() = answeredCount + queueSize
    val progress: Float
        get() = when (status) {
            QuizStatus.COMPLETE -> 1f
            QuizStatus.ACTIVE -> if (totalInRun <= 0) 0f else answeredCount.toFloat() / totalInRun
            else -> 0f
        }
}

class QuizViewModel(
    private val vocabRepository: VocabRepository,
    private val settingsRepository: SettingsRepository,
    private val filter: QuizFilter,
    /** When set, the session practices exactly this saved word ("Practice from History"). */
    private val wordId: Long? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState(filter = filter))
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var queue = QuizSessionQueue(emptyList())
    private var allWords: List<VocabWordEntity> = emptyList()
    private var submitting = false

    init {
        loadQuiz()
    }

    private fun loadQuiz() {
        viewModelScope.launch {
            val words = try {
                vocabRepository.getAllWords()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                emptyList()
            }
            allWords = words
            val selected = if (wordId != null) {
                QuizQueueBuilder.buildSingle(words, wordId)
            } else {
                QuizQueueBuilder.build(words, filter)
            }
            if (selected.isEmpty()) {
                _uiState.update {
                    it.copy(
                        status = QuizStatus.EMPTY,
                        item = null,
                        queueSize = 0,
                    )
                }
                return@launch
            }
            queue = QuizSessionQueue(selected)
            _uiState.update {
                it.copy(
                    status = QuizStatus.ACTIVE,
                    item = queue.current(),
                    step = QuizStep.LEARN,
                    options = emptyList(),
                    selectedOption = null,
                    meaningCorrect = null,
                    spellingInput = "",
                    spellingResult = null,
                    answeredCount = 0,
                    queueSize = queue.size,
                )
            }
        }
    }

    fun onLearnContinue() {
        val state = _uiState.value
        val item = state.item ?: return
        if (state.status != QuizStatus.ACTIVE || state.step != QuizStep.LEARN) return
        val history = allWords
            .sortedBy { if (it.sourceLanguage == item.word.sourceLanguage) 0 else 1 }
            .map { it.translationArabic }
        val options = QuizOptionBuilder.buildOptions(
            correctTranslation = item.word.translationArabic,
            historyTranslations = history,
            fallbackTranslations = OfflineDictionary.translationsFor(item.word.sourceLanguage),
        )
        _uiState.update {
            it.copy(
                step = QuizStep.MEANING,
                options = options,
                selectedOption = null,
                meaningCorrect = null,
                errorMessage = null,
            )
        }
    }

    fun onSelectMeaning(option: String) {
        val state = _uiState.value
        val item = state.item ?: return
        if (state.status != QuizStatus.ACTIVE || state.step != QuizStep.MEANING) return
        if (state.meaningCorrect != null || option !in state.options) return
        val correct = option.trim() == item.word.translationArabic.trim()
        _uiState.update {
            it.copy(
                selectedOption = option,
                meaningCorrect = correct,
            )
        }
    }

    fun onMeaningContinue() {
        val state = _uiState.value
        if (state.status != QuizStatus.ACTIVE || state.step != QuizStep.MEANING) return
        if (state.meaningCorrect == null) return
        _uiState.update {
            it.copy(
                step = QuizStep.SPELLING,
                spellingInput = "",
                spellingResult = null,
                errorMessage = null,
            )
        }
    }

    fun onSpellingInputChange(value: String) {
        val state = _uiState.value
        if (state.status != QuizStatus.ACTIVE || state.step != QuizStep.SPELLING) return
        if (state.spellingResult != null || state.isSubmitting) return
        if (value.length > MAX_INPUT_LENGTH) return
        _uiState.update { it.copy(spellingInput = value) }
    }

    fun onInsertSpecialChar(char: Char) {
        val state = _uiState.value
        if (state.status != QuizStatus.ACTIVE || state.step != QuizStep.SPELLING) return
        if (state.spellingResult != null || state.isSubmitting) return
        if (state.spellingInput.length >= MAX_INPUT_LENGTH) return
        _uiState.update { it.copy(spellingInput = it.spellingInput + char) }
    }

    fun onCheckSpelling() {
        val state = _uiState.value
        val item = state.item ?: return
        if (state.status != QuizStatus.ACTIVE || state.step != QuizStep.SPELLING) return
        if (state.spellingResult != null || state.isSubmitting) return
        if (state.spellingInput.isBlank()) return
        val result = SpellingChecker.check(
            expected = item.word.word,
            actual = state.spellingInput,
            language = item.word.sourceLanguage,
        )
        _uiState.update { it.copy(spellingResult = result) }
    }

    fun onSpellingContinue() {
        val state = _uiState.value
        val currentItem = state.item ?: return
        val meaningOk = state.meaningCorrect ?: return
        val spellingOk = state.spellingResult?.correct ?: return
        if (state.status != QuizStatus.ACTIVE || state.step != QuizStep.SPELLING) return
        if (submitting) return
        submitting = true
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

        viewModelScope.launch {
            val outcome = try {
                vocabRepository.recordQuizAttempt(
                    wordId = currentItem.word.id,
                    meaningCorrect = meaningOk,
                    spellingCorrect = spellingOk,
                    now = System.currentTimeMillis(),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }

            if (outcome == null) {
                submitting = false
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = QuizError.SAVE_FAILED)
                }
                return@launch
            }

            queue.popAndMaybeRequeue(outcome.requeue)
            val nextItem = queue.current()
            val answered = state.answeredCount + 1
            val requeued = state.requeuedCount + if (outcome.requeue) 1 else 0
            val mastered = state.masteredCount + if (outcome.becameMastered) 1 else 0
            val firstTry = state.firstTryCorrectCount +
                if (currentItem.requeueDepth == 0 && meaningOk && spellingOk) 1 else 0
            val hadMistakes = state.hadMistakes || !meaningOk || !spellingOk

            if (nextItem == null) {
                try {
                    // The batch is done: re-arm the automatic quiz prompt for the next batch.
                    settingsRepository.setPromptedUnquizzedCount(0)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    // A settings write failure must never block the summary screen.
                }
                _uiState.update {
                    it.copy(
                        status = QuizStatus.COMPLETE,
                        item = null,
                        step = QuizStep.LEARN,
                        options = emptyList(),
                        selectedOption = null,
                        meaningCorrect = null,
                        spellingInput = "",
                        spellingResult = null,
                        answeredCount = answered,
                        queueSize = 0,
                        requeuedCount = requeued,
                        masteredCount = mastered,
                        firstTryCorrectCount = firstTry,
                        hadMistakes = hadMistakes,
                        isSubmitting = false,
                        errorMessage = null,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        status = QuizStatus.ACTIVE,
                        item = nextItem,
                        step = QuizStep.LEARN,
                        options = emptyList(),
                        selectedOption = null,
                        meaningCorrect = null,
                        spellingInput = "",
                        spellingResult = null,
                        answeredCount = answered,
                        queueSize = queue.size,
                        requeuedCount = requeued,
                        masteredCount = mastered,
                        firstTryCorrectCount = firstTry,
                        hadMistakes = hadMistakes,
                        isSubmitting = false,
                        errorMessage = null,
                    )
                }
            }
            submitting = false
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    companion object {
        private const val MAX_INPUT_LENGTH = 80

        fun factory(
            vocabRepository: VocabRepository,
            settingsRepository: SettingsRepository,
            filter: QuizFilter,
            wordId: Long? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                QuizViewModel(
                    vocabRepository = vocabRepository,
                    settingsRepository = settingsRepository,
                    filter = filter,
                    wordId = wordId,
                )
            }
        }
    }
}
