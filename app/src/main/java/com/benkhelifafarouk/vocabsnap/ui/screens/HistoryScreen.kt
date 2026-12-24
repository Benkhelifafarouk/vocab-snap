package com.benkhelifafarouk.vocabsnap.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.benkhelifafarouk.vocabsnap.R
import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import com.benkhelifafarouk.vocabsnap.domain.DateFilter
import com.benkhelifafarouk.vocabsnap.domain.HistoryQuery
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.MasteryFilter
import com.benkhelifafarouk.vocabsnap.domain.MasteryPolicy
import com.benkhelifafarouk.vocabsnap.domain.QuizFilter
import com.benkhelifafarouk.vocabsnap.ui.components.AppCard
import com.benkhelifafarouk.vocabsnap.ui.components.DirectionalText
import com.benkhelifafarouk.vocabsnap.ui.components.MasteryBadgeChip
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

@Composable
fun HistoryScreen(
    words: List<VocabWordEntity>,
    onPlayAudio: (VocabWordEntity) -> Unit,
    onToggleStar: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onStartQuiz: (QuizFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var masteryFilter by rememberSaveable { mutableStateOf(MasteryFilter.ALL) }
    var dateFilter by rememberSaveable { mutableStateOf(DateFilter.ANY) }
    var showQuizModes by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<VocabWordEntity?>(null) }

    val filtered = HistoryQuery.filter(
        words = words,
        searchQuery = searchQuery,
        masteryFilter = masteryFilter,
        dateFilter = dateFilter,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.history_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.history_search_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.history_search_cd),
                    tint = TextSecondary,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.input_clear_cd),
                            tint = TextSecondary,
                        )
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = Mint,
                focusedBorderColor = Mint,
                unfocusedBorderColor = OutlineVariant,
                focusedContainerColor = SurfaceLow,
                unfocusedContainerColor = SurfaceLow,
                focusedPlaceholderColor = TextSecondary,
                unfocusedPlaceholderColor = TextSecondary,
            ),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MasteryFilter.entries.forEach { filter ->
                val label = stringResource(
                    when (filter) {
                        MasteryFilter.ALL -> R.string.filter_all
                        MasteryFilter.NEW -> R.string.filter_new
                        MasteryFilter.STRUGGLING -> R.string.filter_struggling
                        MasteryFilter.MASTERED -> R.string.filter_mastered
                    },
                )
                FilterChip(
                    selected = masteryFilter == filter,
                    onClick = { masteryFilter = filter },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SurfaceMid,
                        labelColor = TextSecondary,
                        selectedContainerColor = MintContainer,
                        selectedLabelColor = Mint,
                    ),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.date_filter_label),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DateFilter.entries.forEach { filter ->
                    DateFilterChip(
                        label = stringResource(
                            when (filter) {
                                DateFilter.ANY -> R.string.date_any
                                DateFilter.TODAY -> R.string.date_today
                                DateFilter.LAST_7_DAYS -> R.string.date_7_days
                                DateFilter.LAST_30_DAYS -> R.string.date_30_days
                            },
                        ),
                        selected = dateFilter == filter,
                        onClick = { dateFilter = filter },
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.history_count, filtered.size),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { showQuizModes = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Mint,
                contentColor = OnMint,
                disabledContainerColor = SurfaceHigh,
                disabledContentColor = TextSecondary,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.start_quiz_from_history),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(10.dp))

        when {
            words.isEmpty() -> EmptyHistoryState(
                title = stringResource(R.string.empty_history_title),
                body = stringResource(R.string.empty_history_body),
                modifier = Modifier.weight(1f),
            )

            filtered.isEmpty() -> EmptyHistoryState(
                title = stringResource(R.string.empty_filter_title),
                body = stringResource(R.string.empty_filter_body),
                modifier = Modifier.weight(1f),
            )

            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
            ) {
                items(items = filtered, key = { it.id }) { word ->
                    HistoryWordCard(
                        word = word,
                        onPlayAudio = { onPlayAudio(word) },
                        onToggleStar = { onToggleStar(word.id) },
                        onDeleteRequest = { pendingDelete = word },
                    )
                }
            }
        }
    }

    pendingDelete?.let { word ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = SurfaceHigh,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.delete_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_dialog_body, word.word),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(word.id)
                        pendingDelete = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel), color = TextSecondary)
                }
            },
        )
    }

    if (showQuizModes) {
        QuizModeDialog(
            words = words,
            onDismiss = { showQuizModes = false },
            onSelect = { filter ->
                showQuizModes = false
                onStartQuiz(filter)
            },
        )
    }
}

@Composable
private fun DateFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) Sky.copy(alpha = 0.18f) else SurfaceMid,
        contentColor = if (selected) Sky else TextSecondary,
        border = BorderStroke(1.dp, if (selected) Sky.copy(alpha = 0.6f) else OutlineVariant),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyHistoryState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Mint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.List,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HistoryWordCard(
    word: VocabWordEntity,
    onPlayAudio: () -> Unit,
    onToggleStar: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val languageTag = if (word.sourceLanguage == Languages.GERMAN) "DE" else "EN"
    val meta = buildString {
        append(stringResource(R.string.searched_count, word.searchCount))
        if (word.errorCount > 0) {
            append(" · ")
            append(
                if (word.errorCount == 1) {
                    stringResource(R.string.error_count_one)
                } else {
                    stringResource(R.string.error_count, word.errorCount)
                },
            )
        }
    }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (word.starred) Color(0xFF17273A) else MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 14.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DirectionalText(
                    text = word.word,
                    isRtl = false,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SurfaceHigh,
                ) {
                    Text(
                        text = languageTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                MasteryBadgeChip(badge = MasteryPolicy.badgeFor(word))
            }
            Spacer(Modifier.height(5.dp))
            DirectionalText(
                text = word.translationArabic,
                isRtl = true,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                color = Mint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onPlayAudio,
                    shape = CircleShape,
                    color = Mint.copy(alpha = 0.14f),
                    contentColor = Mint,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.play_audio_cd),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = if (word.starred) Icons.Rounded.Star else Icons.Rounded.Star,
                        contentDescription = stringResource(
                            if (word.starred) R.string.unstar_word_cd else R.string.star_word_cd,
                        ),
                        tint = if (word.starred) Amber else TextSecondary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onDeleteRequest,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.delete_word_cd),
                        tint = TextSecondary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizModeDialog(
    words: List<VocabWordEntity>,
    onDismiss: () -> Unit,
    onSelect: (QuizFilter) -> Unit,
) {
    val options = listOf(
        QuizModeOption(
            filter = QuizFilter.SMART,
            title = stringResource(R.string.quiz_mode_smart_title),
            description = stringResource(R.string.quiz_mode_smart_desc),
            count = words.count { !MasteryPolicy.isMastered(it) },
            icon = Icons.Rounded.Star,
            accent = Mint,
        ),
        QuizModeOption(
            filter = QuizFilter.ALL,
            title = stringResource(R.string.quiz_mode_all_title),
            description = stringResource(R.string.quiz_mode_all_desc),
            count = words.size,
            icon = Icons.AutoMirrored.Rounded.List,
            accent = Sky,
        ),
        QuizModeOption(
            filter = QuizFilter.NEW,
            title = stringResource(R.string.quiz_mode_new_title),
            description = stringResource(R.string.quiz_mode_new_desc),
            count = words.count { MasteryPolicy.isNew(it) },
            icon = Icons.Rounded.AddCircle,
            accent = Lavender,
        ),
        QuizModeOption(
            filter = QuizFilter.WRONG,
            title = stringResource(R.string.quiz_mode_wrong_title),
            description = stringResource(R.string.quiz_mode_wrong_desc),
            count = words.count { MasteryPolicy.isStruggling(it) },
            icon = Icons.Rounded.Warning,
            accent = Coral,
        ),
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SurfaceHigh,
            contentColor = TextPrimary,
            border = BorderStroke(1.dp, OutlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Text(
                    text = stringResource(R.string.quiz_mode_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.quiz_mode_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                options.forEach { option ->
                    val enabled = option.count > 0
                    Surface(
                        onClick = { onSelect(option.filter) },
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (enabled) 1f else 0.45f)
                            .padding(vertical = 5.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceMid,
                        border = BorderStroke(1.dp, OutlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(option.accent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = option.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (option.count == 1) {
                                        stringResource(R.string.quiz_mode_count_one)
                                    } else {
                                        stringResource(R.string.quiz_mode_count, option.count)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = option.accent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Spacer(Modifier.height(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = option.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private data class QuizModeOption(
    val filter: QuizFilter,
    val title: String,
    val description: String,
    val count: Int,
    val icon: ImageVector,
    val accent: Color,
)
