package com.benkhelifafarouk.vocabsnap.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.benkhelifafarouk.vocabsnap.R
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationFailureReason
import com.benkhelifafarouk.vocabsnap.domain.HistoryStats
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.TextNormalizer
import com.benkhelifafarouk.vocabsnap.ui.MainUiState
import com.benkhelifafarouk.vocabsnap.ui.components.AppCard
import com.benkhelifafarouk.vocabsnap.ui.components.DirectionalText
import com.benkhelifafarouk.vocabsnap.ui.components.GradientButton
import com.benkhelifafarouk.vocabsnap.ui.components.languageNameRes
import com.benkhelifafarouk.vocabsnap.ui.components.languageNativeName
import com.benkhelifafarouk.vocabsnap.ui.icons.VocabIcons
import com.benkhelifafarouk.vocabsnap.ui.theme.Amber
import com.benkhelifafarouk.vocabsnap.ui.theme.Mint
import com.benkhelifafarouk.vocabsnap.ui.theme.MintContainer
import com.benkhelifafarouk.vocabsnap.ui.theme.OutlineVariant
import com.benkhelifafarouk.vocabsnap.ui.theme.Sky
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceHigh
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceLow
import com.benkhelifafarouk.vocabsnap.ui.theme.TextPrimary
import com.benkhelifafarouk.vocabsnap.ui.theme.TextSecondary
import com.benkhelifafarouk.vocabsnap.ui.tts.TtsController

@Composable
fun HomeScreen(
    state: MainUiState,
    tts: TtsController,
    onQueryChange: (String) -> Unit,
    onSourceLanguageChange: (String) -> Unit,
    onSwapLanguages: () -> Unit,
    onTranslate: () -> Unit,
    onToggleStar: (Long) -> Unit,
    onPracticeWord: (Long) -> Unit,
    onStartQuiz: () -> Unit,
    onDismissQuizPrompt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val translate = state.translate
    val canTranslate = TextNormalizer.cleanQuery(translate.query).isNotEmpty() && !translate.isLoading
    val unquizzed = state.stats.unquizzedCount
    val reviewBacklog = (state.stats.total - state.stats.masteredCount - unquizzed).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.home_hero_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.home_hero_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(14.dp))

        StatsRow(stats = state.stats)
        Spacer(Modifier.height(14.dp))

        if (unquizzed >= state.settings.quizThreshold) {
            QuizBanner(
                unquizzedCount = unquizzed,
                reviewBacklog = reviewBacklog,
                onStartQuiz = onStartQuiz,
            )
            Spacer(Modifier.height(14.dp))
        }

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Google-Translate-style language bar: From [source ▾] ⇄ To [target]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.source_language),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        SourceLanguageDropdown(
                            selectedLanguage = translate.sourceLanguage,
                            enabled = !translate.isLoading,
                            onLanguageSelect = onSourceLanguageChange,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.target_language),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TargetLanguagePill(language = translate.targetLanguage)
                            Spacer(Modifier.width(6.dp))
                            SwapLanguagesButton(
                                enabled = !translate.isLoading,
                                onClick = onSwapLanguages,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = translate.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !translate.isLoading,
                    label = { Text(stringResource(R.string.input_label)) },
                    placeholder = { Text(stringResource(R.string.input_placeholder)) },
                    trailingIcon = {
                        if (translate.query.isNotEmpty() && !translate.isLoading) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.input_clear_cd),
                                    tint = TextSecondary,
                                )
                            }
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = RoundedCornerShape(18.dp),
                    minLines = 1,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { if (canTranslate) onTranslate() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        disabledTextColor = TextSecondary,
                        focusedContainerColor = SurfaceLow,
                        unfocusedContainerColor = SurfaceLow,
                        disabledContainerColor = SurfaceLow,
                        cursorColor = Mint,
                        focusedBorderColor = Mint,
                        unfocusedBorderColor = OutlineVariant,
                        disabledBorderColor = OutlineVariant,
                        focusedLabelColor = Mint,
                        unfocusedLabelColor = TextSecondary,
                        disabledLabelColor = TextSecondary,
                        focusedPlaceholderColor = TextSecondary,
                        unfocusedPlaceholderColor = TextSecondary,
                    ),
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = if (translate.isLoading) {
                        stringResource(R.string.translating)
                    } else {
                        stringResource(R.string.translate_button)
                    },
                    onClick = onTranslate,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canTranslate,
                    loading = translate.isLoading,
                    icon = if (translate.isLoading) null else Icons.Rounded.Check,
                )
            }
        }

        val error = translate.error
        if (error != null) {
            Spacer(Modifier.height(16.dp))
            ErrorCard(
                reason = error,
                sourceLanguage = translate.sourceLanguage,
                targetLanguage = translate.targetLanguage,
            )
        }

        val result = translate.result
        if (result != null) {
            Spacer(Modifier.height(16.dp))
            TranslationResultCard(
                result = result,
                savedWord = state.words.firstOrNull { it.id == result.savedWordId },
                tts = tts,
                onToggleStar = onToggleStar,
                onPractice = onPracticeWord,
            )
        }

        Spacer(Modifier.height(18.dp))
        HowItWorksCard(threshold = state.settings.quizThreshold)
        Spacer(Modifier.height(12.dp))
        TipCard()
        Spacer(Modifier.height(28.dp))
    }

    if (state.showQuizPromptDialog) {
        QuizPromptDialog(
            unquizzedCount = unquizzed,
            onDismiss = onDismissQuizPrompt,
            onStartQuiz = onStartQuiz,
        )
    }
}

@Composable
private fun StatsRow(stats: HistoryStats) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatCard(
            value = stats.total,
            label = stringResource(R.string.stat_saved),
            accent = Sky,
            modifier = Modifier.weight(1f),
        )
        StatCard(
            value = stats.masteredCount,
            label = stringResource(R.string.stat_mastered),
            accent = Mint,
            modifier = Modifier.weight(1f),
        )
        StatCard(
            value = stats.strugglingCount,
            label = stringResource(R.string.stat_review),
            accent = Amber,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatCard(
    value: Int,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineSmall,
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

@Composable
private fun SourceLanguageDropdown(
    selectedLanguage: String,
    enabled: Boolean,
    onLanguageSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            enabled = enabled,
            shape = RoundedCornerShape(13.dp),
            color = MintContainer,
            contentColor = Mint,
            border = BorderStroke(1.dp, Mint.copy(alpha = 0.7f)),
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = Languages.shortCode(selectedLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = Mint.copy(alpha = 0.75f),
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = languageNativeName(selectedLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = stringResource(R.string.source_select_cd),
                    tint = Mint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            Languages.sourceOptions.forEach { language ->
                val selected = language == selectedLanguage
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = Languages.shortCode(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(26.dp),
                            )
                            Text(
                                text = languageNativeName(language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onLanguageSelect(language)
                    },
                    trailingIcon = {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Mint,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SwapLanguagesButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = SurfaceHigh,
        contentColor = if (enabled) Mint else TextSecondary,
        border = BorderStroke(1.dp, OutlineVariant),
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VocabIcons.SwapHoriz,
                contentDescription = stringResource(R.string.swap_languages_cd),
                tint = if (enabled) Mint else TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TargetLanguagePill(language: String) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = SurfaceHigh,
        border = BorderStroke(1.dp, OutlineVariant),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            DirectionalText(
                text = languageNativeName(language),
                isRtl = language == Languages.ARABIC,
                style = MaterialTheme.typography.labelLarge,
                color = Mint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuizBanner(
    unquizzedCount: Int,
    reviewBacklog: Int,
    onStartQuiz: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF124C42), Color(0xFF173A56)),
                ),
            )
            .border(1.dp, Mint.copy(alpha = 0.35f), shape)
            .padding(18.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Mint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Mint,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (unquizzedCount == 1) {
                            stringResource(R.string.quiz_banner_title_one)
                        } else {
                            stringResource(R.string.quiz_banner_title, unquizzedCount)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    if (reviewBacklog > 0) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.quiz_banner_review_extra, reviewBacklog),
                            style = MaterialTheme.typography.labelMedium,
                            color = Mint,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.quiz_banner_body),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary.copy(alpha = 0.82f),
            )
            Spacer(Modifier.height(14.dp))
            GradientButton(
                text = stringResource(R.string.start_quiz),
                onClick = onStartQuiz,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.CheckCircle,
            )
        }
    }
}

@Composable
private fun ErrorCard(
    reason: TranslationFailureReason,
    sourceLanguage: String,
    targetLanguage: String,
) {
    val message = when (reason) {
        TranslationFailureReason.EMPTY_INPUT -> stringResource(R.string.error_empty_input)
        TranslationFailureReason.UNSUPPORTED_LANGUAGE -> stringResource(R.string.error_unsupported)
        TranslationFailureReason.NO_OFFLINE_DICTIONARY -> stringResource(
            R.string.error_no_offline_dictionary,
            stringResource(languageNameRes(sourceLanguage)),
            stringResource(languageNameRes(targetLanguage)),
        )
        TranslationFailureReason.OFFLINE_WORD_NOT_FOUND -> stringResource(R.string.error_not_found_offline)
        TranslationFailureReason.MODEL_UNAVAILABLE -> stringResource(R.string.error_model_unavailable)
        TranslationFailureReason.UNKNOWN -> stringResource(R.string.error_unknown)
    }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun HowItWorksCard(threshold: Int) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.how_it_works_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.how_it_works_body, threshold),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniStep(
                    number = "1",
                    icon = Icons.Rounded.PlayArrow,
                    label = stringResource(R.string.quiz_step_learn),
                    modifier = Modifier.weight(1f),
                )
                MiniStep(
                    number = "2",
                    icon = Icons.Rounded.CheckCircle,
                    label = stringResource(R.string.quiz_step_meaning),
                    modifier = Modifier.weight(1f),
                )
                MiniStep(
                    number = "3",
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.quiz_step_spelling),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MiniStep(
    number: String,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceLow,
        border = BorderStroke(1.dp, OutlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = Mint, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TipCard() {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color(0xFF1A2338),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = Amber,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.tip_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = Amber,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.tip_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun QuizPromptDialog(
    unquizzedCount: Int,
    onDismiss: () -> Unit,
    onStartQuiz: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        iconContentColor = Mint,
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Mint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.quiz_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = if (unquizzedCount == 1) {
                    stringResource(R.string.quiz_dialog_body_one)
                } else {
                    stringResource(R.string.quiz_dialog_body, unquizzedCount)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onStartQuiz,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Mint,
                    contentColor = com.benkhelifafarouk.vocabsnap.ui.theme.OnMint,
                ),
            ) {
                Text(
                    text = stringResource(R.string.quiz_dialog_start),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.quiz_dialog_later),
                    color = TextSecondary,
                )
            }
        },
    )
}
