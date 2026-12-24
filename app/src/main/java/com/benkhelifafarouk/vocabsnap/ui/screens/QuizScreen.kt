package com.benkhelifafarouk.vocabsnap.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.benkhelifafarouk.vocabsnap.R
import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import com.benkhelifafarouk.vocabsnap.domain.DiffPart
import com.benkhelifafarouk.vocabsnap.domain.DiffType
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.QuizQueueItem
import com.benkhelifafarouk.vocabsnap.ui.QuizError
import com.benkhelifafarouk.vocabsnap.ui.components.languageNameRes
import com.benkhelifafarouk.vocabsnap.ui.QuizStatus
import com.benkhelifafarouk.vocabsnap.ui.QuizStep
import com.benkhelifafarouk.vocabsnap.ui.QuizUiState
import com.benkhelifafarouk.vocabsnap.ui.QuizViewModel
import com.benkhelifafarouk.vocabsnap.ui.components.AppCard
import com.benkhelifafarouk.vocabsnap.ui.components.DirectionalText
import com.benkhelifafarouk.vocabsnap.ui.components.GradientButton
import com.benkhelifafarouk.vocabsnap.ui.theme.Amber
import com.benkhelifafarouk.vocabsnap.ui.theme.Coral
import com.benkhelifafarouk.vocabsnap.ui.theme.Lavender
import com.benkhelifafarouk.vocabsnap.ui.theme.Mint
import com.benkhelifafarouk.vocabsnap.ui.theme.MintContainer
import com.benkhelifafarouk.vocabsnap.ui.theme.OnMint
import com.benkhelifafarouk.vocabsnap.ui.theme.OutlineVariant
import com.benkhelifafarouk.vocabsnap.ui.theme.Sky
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceHigh
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceLow
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceMid
import com.benkhelifafarouk.vocabsnap.ui.theme.TextPrimary
import com.benkhelifafarouk.vocabsnap.ui.theme.TextSecondary
import com.benkhelifafarouk.vocabsnap.ui.tts.TtsController
import com.benkhelifafarouk.vocabsnap.ui.tts.TtsStatus

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    tts: TtsController,
    onClose: () -> Unit,
    onGoHome: () -> Unit,
    onGoHistory: () -> Unit,
    onPracticeWrong: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = state.status == QuizStatus.ACTIVE) {
        showExitDialog = true
    }

    val currentItem = state.item
    LaunchedEffect(currentItem?.token, state.step) {
        if (currentItem != null &&
            state.status == QuizStatus.ACTIVE &&
            (state.step == QuizStep.LEARN || state.step == QuizStep.MEANING)
        ) {
            tts.speak(currentItem.word.word, currentItem.word.sourceLanguage, slow = false)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            QuizTopBar(
                state = state,
                onCloseRequest = {
                    if (state.status == QuizStatus.ACTIVE) showExitDialog = true else onClose()
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (state.status) {
                QuizStatus.LOADING -> QuizLoading()
                QuizStatus.EMPTY -> QuizEmpty(onClose = onClose)
                QuizStatus.COMPLETE -> QuizComplete(
                    state = state,
                    onGoHome = onGoHome,
                    onGoHistory = onGoHistory,
                    onPracticeWrong = onPracticeWrong,
                )

                QuizStatus.ACTIVE -> ActiveQuiz(
                    state = state,
                    tts = tts,
                    viewModel = viewModel,
                )
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = SurfaceHigh,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.quiz_exit_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.quiz_exit_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onClose()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.quiz_exit_leave), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.quiz_exit_stay), color = Mint)
                }
            },
        )
    }
}

@Composable
private fun QuizTopBar(
    state: QuizUiState,
    onCloseRequest: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onCloseRequest,
            shape = CircleShape,
            color = SurfaceHigh,
            contentColor = TextPrimary,
            border = BorderStroke(1.dp, OutlineVariant),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.quiz_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
            )
            if (state.status == QuizStatus.ACTIVE) {
                Text(
                    text = stringResource(R.string.quiz_step_of, state.step.ordinal + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = Mint,
                )
            }
        }
        if (state.status == QuizStatus.ACTIVE) {
            Surface(
                shape = RoundedCornerShape(50),
                color = SurfaceHigh,
                border = BorderStroke(1.dp, OutlineVariant),
            ) {
                Text(
                    text = stringResource(R.string.quiz_remaining, state.queueSize),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ActiveQuiz(
    state: QuizUiState,
    tts: TtsController,
    viewModel: QuizViewModel,
) {
    val item = state.item ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = Mint,
            trackColor = SurfaceHigh,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.quiz_position, state.position, state.totalInRun.coerceAtLeast(1)),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.weight(1f),
            )
            if (state.requeuedCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Amber.copy(alpha = 0.14f),
                    contentColor = Amber,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.quiz_requeued_chip, state.requeuedCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        StepIndicator(currentStep = state.step)
        Spacer(Modifier.height(14.dp))

        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                when (state.step) {
                    QuizStep.LEARN -> LearnStep(item = item, tts = tts)
                    QuizStep.MEANING -> MeaningStep(
                        state = state,
                        item = item,
                        tts = tts,
                        onSelectMeaning = viewModel::onSelectMeaning,
                    )

                    QuizStep.SPELLING -> SpellingStep(
                        state = state,
                        item = item,
                        tts = tts,
                        onSpellingInputChange = viewModel::onSpellingInputChange,
                        onInsertSpecialChar = viewModel::onInsertSpecialChar,
                        onCheckSpelling = viewModel::onCheckSpelling,
                    )
                }
                Spacer(Modifier.height(18.dp))
            }
        }

        state.errorMessage?.let { error ->
            if (error == QuizError.SAVE_FAILED) {
                Text(
                    text = stringResource(R.string.quiz_error_save),
                    style = MaterialTheme.typography.bodySmall,
                    color = Coral,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }

        when (state.step) {
            QuizStep.LEARN -> GradientButton(
                text = stringResource(R.string.quiz_got_it),
                onClick = viewModel::onLearnContinue,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.AutoMirrored.Filled.ArrowForward,
            )

            QuizStep.MEANING -> {
                if (state.meaningCorrect != null) {
                    GradientButton(
                        text = stringResource(
                            if (state.meaningCorrect == true) {
                                R.string.quiz_meaning_continue
                            } else {
                                R.string.quiz_continue_spelling
                            },
                        ),
                        onClick = viewModel::onMeaningContinue,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                    )
                }
            }

            QuizStep.SPELLING -> {
                if (state.spellingResult == null) {
                    GradientButton(
                        text = stringResource(R.string.quiz_check_spelling),
                        onClick = viewModel::onCheckSpelling,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.spellingInput.isNotBlank() && !state.isSubmitting,
                        icon = Icons.Rounded.Check,
                    )
                } else {
                    GradientButton(
                        text = stringResource(R.string.quiz_continue),
                        onClick = viewModel::onSpellingContinue,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSubmitting,
                        loading = state.isSubmitting,
                        icon = if (state.isSubmitting) null else Icons.AutoMirrored.Filled.ArrowForward,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun StepIndicator(currentStep: QuizStep) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        QuizStep.entries.forEachIndexed { index, step ->
            val completed = index < currentStep.ordinal
            val active = index == currentStep.ordinal
            val accent = if (active) Mint else if (completed) Mint.copy(alpha = 0.75f) else TextSecondary
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = if (active) MintContainer.copy(alpha = 0.75f) else SurfaceLow,
                contentColor = accent,
                border = BorderStroke(
                    1.dp,
                    if (active) Mint.copy(alpha = 0.75f) else OutlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (completed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp),
                            )
                        } else {
                            Text(
                                text = (index + 1).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            when (step) {
                                QuizStep.LEARN -> R.string.quiz_step_learn
                                QuizStep.MEANING -> R.string.quiz_step_meaning
                                QuizStep.SPELLING -> R.string.quiz_step_spelling
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepPill(
    icon: ImageVector,
    label: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.13f),
        contentColor = accent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun LearnStep(
    item: QuizQueueItem,
    tts: TtsController,
) {
    val word = item.word
    Column(modifier = Modifier.fillMaxWidth()) {
        StepPill(
            icon = Icons.Rounded.PlayArrow,
            label = stringResource(R.string.quiz_learn_label),
            accent = Mint,
        )
        Spacer(Modifier.height(12.dp))
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SurfaceMid,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DirectionalText(
                    text = word.word,
                    isRtl = false,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                DirectionalText(
                    text = word.translationArabic,
                    isRtl = true,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Mint,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AudioActionButton(
                        icon = Icons.Rounded.Refresh,
                        label = stringResource(R.string.replay),
                        accent = Mint,
                        onClick = { tts.speak(word.word, word.sourceLanguage, slow = false) },
                    )
                    AudioActionButton(
                        icon = Icons.Rounded.PlayArrow,
                        label = stringResource(R.string.slow_pronunciation),
                        accent = Amber,
                        onClick = { tts.speak(word.word, word.sourceLanguage, slow = true) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.quiz_tts_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                if (tts.status is TtsStatus.Unavailable) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.tts_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = Coral,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.quiz_learn_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        RequeueNote()
    }
}

@Composable
private fun RequeueNote() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceLow,
        border = BorderStroke(1.dp, OutlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = Amber,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.quiz_requeue_note),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun AudioActionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = SurfaceHigh,
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MeaningStep(
    state: QuizUiState,
    item: QuizQueueItem,
    tts: TtsController,
    onSelectMeaning: (String) -> Unit,
) {
    val word = item.word
    val answered = state.meaningCorrect != null
    Column(modifier = Modifier.fillMaxWidth()) {
        StepPill(
            icon = Icons.Rounded.CheckCircle,
            label = stringResource(R.string.quiz_meaning_label),
            accent = Lavender,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.quiz_meaning_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SurfaceMid,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DirectionalText(
                    text = word.word,
                    isRtl = false,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.width(10.dp))
                Surface(
                    onClick = { tts.speak(word.word, word.sourceLanguage, slow = false) },
                    shape = CircleShape,
                    color = Mint.copy(alpha = 0.15f),
                    contentColor = Mint,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.play_audio_cd),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        state.options.forEachIndexed { index, option ->
            val isCorrectOption = option.trim() == word.translationArabic.trim()
            val isSelected = state.selectedOption == option
            val background = when {
                answered && isCorrectOption -> Mint.copy(alpha = 0.16f)
                answered && isSelected && !isCorrectOption -> Coral.copy(alpha = 0.15f)
                else -> SurfaceMid
            }
            val borderColor = when {
                answered && isCorrectOption -> Mint
                answered && isSelected && !isCorrectOption -> Coral
                else -> OutlineVariant
            }
            val accent = when {
                answered && isCorrectOption -> Mint
                answered && isSelected && !isCorrectOption -> Coral
                else -> Lavender
            }
            Surface(
                onClick = { onSelectMeaning(option) },
                enabled = !answered,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 9.dp),
                shape = RoundedCornerShape(18.dp),
                color = background,
                contentColor = TextPrimary,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            answered && isCorrectOption -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Mint,
                                modifier = Modifier.size(17.dp),
                            )

                            answered && isSelected && !isCorrectOption -> Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = Coral,
                                modifier = Modifier.size(17.dp),
                            )

                            else -> Text(
                                text = ('A' + index).toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    DirectionalText(
                        text = option,
                        isRtl = true,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            answered && isCorrectOption -> Mint
                            answered && isSelected && !isCorrectOption -> Coral
                            else -> TextPrimary
                        },
                    )
                }
            }
        }
        if (answered) {
            val correct = state.meaningCorrect == true
            Spacer(Modifier.height(3.dp))
            FeedbackBanner(
                correct = correct,
                title = stringResource(if (correct) R.string.quiz_correct else R.string.quiz_wrong_meaning),
                body = if (correct) stringResource(R.string.quiz_correct_body) else null,
            )
        }
    }
}

@Composable
private fun SpellingStep(
    state: QuizUiState,
    item: QuizQueueItem,
    tts: TtsController,
    onSpellingInputChange: (String) -> Unit,
    onInsertSpecialChar: (Char) -> Unit,
    onCheckSpelling: () -> Unit,
) {
    val word = item.word
    val result = state.spellingResult
    val locked = result != null || state.isSubmitting
    val languageName = stringResource(languageNameRes(word.sourceLanguage))

    Column(modifier = Modifier.fillMaxWidth()) {
        StepPill(
            icon = Icons.Rounded.Edit,
            label = stringResource(R.string.quiz_spelling_label),
            accent = Amber,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.quiz_spelling_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SurfaceMid,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DirectionalText(
                    text = word.translationArabic,
                    isRtl = true,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Mint,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    onClick = { tts.speak(word.word, word.sourceLanguage, slow = false) },
                    shape = RoundedCornerShape(50),
                    color = SurfaceHigh,
                    contentColor = TextPrimary,
                    border = BorderStroke(1.dp, OutlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Mint,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.quiz_audio_hint),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.quiz_input_label, languageName),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(6.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = state.spellingInput,
                onValueChange = onSpellingInputChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = !locked,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.quiz_input_placeholder)) },
                trailingIcon = {
                    if (result != null) {
                        Icon(
                            imageVector = if (result.correct) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                            contentDescription = null,
                            tint = if (result.correct) Mint else Coral,
                        )
                    }
                },
                textStyle = MaterialTheme.typography.titleMedium,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (!locked && state.spellingInput.isNotBlank()) onCheckSpelling() },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    disabledTextColor = TextPrimary,
                    focusedContainerColor = SurfaceLow,
                    unfocusedContainerColor = SurfaceLow,
                    disabledContainerColor = SurfaceLow,
                    cursorColor = Mint,
                    focusedBorderColor = Mint,
                    unfocusedBorderColor = OutlineVariant,
                    disabledBorderColor = when {
                        result == null -> OutlineVariant
                        result.correct -> Mint
                        else -> Coral
                    },
                    focusedPlaceholderColor = TextSecondary,
                    unfocusedPlaceholderColor = TextSecondary,
                    disabledPlaceholderColor = TextSecondary,
                ),
            )
        }

        val specialChars = Languages.specialCharacters(word.sourceLanguage)
        if (specialChars.isNotEmpty() && !locked) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(
                    if (word.sourceLanguage == Languages.GERMAN) {
                        R.string.quiz_german_keys
                    } else {
                        R.string.quiz_special_keys
                    },
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                specialChars.forEach { char ->
                    Surface(
                        onClick = { onInsertSpecialChar(char) },
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceHigh,
                        contentColor = Mint,
                        border = BorderStroke(1.dp, OutlineVariant),
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = char.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        if (result != null) {
            Spacer(Modifier.height(14.dp))
            if (result.correct) {
                FeedbackBanner(
                    correct = true,
                    title = stringResource(R.string.quiz_spelling_correct),
                    body = stringResource(R.string.quiz_correct_body),
                )
            } else {
                FeedbackBanner(
                    correct = false,
                    title = stringResource(R.string.quiz_wrong_spelling),
                    body = null,
                )
                Spacer(Modifier.height(10.dp))
                SpellingDiffCard(result = result)
            }
        }
    }
}

@Composable
private fun FeedbackBanner(
    correct: Boolean,
    title: String,
    body: String?,
) {
    val accent = if (correct) Mint else Coral
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
                if (body != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpellingDiffCard(result: com.benkhelifafarouk.vocabsnap.domain.SpellingResult) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = SurfaceMid,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.quiz_your_answer),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            LetterRow(parts = result.diff, showActual = true)
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.quiz_expected_letters),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            LetterRow(parts = result.diff, showActual = false)
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.quiz_correct_answer, result.originalExpected),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterRow(
    parts: List<DiffPart>,
    showActual: Boolean,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        parts.forEach { part ->
            val char = if (showActual) part.actual else part.expected
            if (char != null) {
                val matched = part.type == DiffType.MATCH
                val color = if (matched) Mint else Coral
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = displayChar(char),
                        style = MaterialTheme.typography.titleSmall,
                        color = color,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private fun displayChar(char: Char): String = if (char == ' ') "␣" else char.toString()

@Composable
private fun QuizLoading() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = Mint)
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.quiz_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun QuizEmpty(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Mint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.List,
                contentDescription = null,
                tint = Mint,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.quiz_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.quiz_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        GradientButton(
            text = stringResource(R.string.quiz_empty_action),
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun QuizComplete(
    state: QuizUiState,
    onGoHome: () -> Unit,
    onGoHistory: () -> Unit,
    onPracticeWrong: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Mint, Sky))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = OnMint,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.quiz_complete_title),
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.quiz_complete_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ResultStatCard(
                value = state.answeredCount,
                label = stringResource(R.string.quiz_stat_practiced),
                accent = Mint,
                modifier = Modifier.weight(1f),
            )
            ResultStatCard(
                value = state.firstTryCorrectCount,
                label = stringResource(R.string.quiz_stat_first_try),
                accent = Sky,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ResultStatCard(
                value = state.requeuedCount,
                label = stringResource(R.string.quiz_stat_requeued),
                accent = Amber,
                modifier = Modifier.weight(1f),
            )
            ResultStatCard(
                value = state.masteredCount,
                label = stringResource(R.string.quiz_stat_mastered),
                accent = Lavender,
                modifier = Modifier.weight(1f),
            )
        }
        if (state.hadMistakes) {
            Spacer(Modifier.height(14.dp))
            RequeueNote()
        }
        Spacer(Modifier.height(20.dp))
        if (state.hadMistakes) {
            GradientButton(
                text = stringResource(R.string.quiz_complete_wrong),
                onClick = onPracticeWrong,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Refresh,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onGoHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, OutlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.List,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.quiz_complete_history),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onGoHome,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.quiz_complete_home),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
        } else {
            GradientButton(
                text = stringResource(R.string.quiz_complete_home),
                onClick = onGoHome,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Check,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onGoHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, OutlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.List,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.quiz_complete_history),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ResultStatCard(
    value: Int,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
