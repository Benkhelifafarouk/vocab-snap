package com.benkhelifafarouk.vocabsnap.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benkhelifafarouk.vocabsnap.R
import com.benkhelifafarouk.vocabsnap.data.local.VocabWordEntity
import com.benkhelifafarouk.vocabsnap.data.translation.ExampleSentence
import com.benkhelifafarouk.vocabsnap.data.translation.NounInfo
import com.benkhelifafarouk.vocabsnap.data.translation.PartOfSpeech
import com.benkhelifafarouk.vocabsnap.data.translation.TranslationProvider
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.ui.TranslateResultUi
import com.benkhelifafarouk.vocabsnap.ui.components.AppCard
import com.benkhelifafarouk.vocabsnap.ui.components.DirectionalText
import com.benkhelifafarouk.vocabsnap.ui.icons.VocabIcons
import com.benkhelifafarouk.vocabsnap.ui.theme.Amber
import com.benkhelifafarouk.vocabsnap.ui.theme.Coral
import com.benkhelifafarouk.vocabsnap.ui.theme.Lavender
import com.benkhelifafarouk.vocabsnap.ui.theme.Mint
import com.benkhelifafarouk.vocabsnap.ui.theme.MintContainer
import com.benkhelifafarouk.vocabsnap.ui.theme.OutlineVariant
import com.benkhelifafarouk.vocabsnap.ui.theme.Sky
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceHigh
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceLow
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceMid
import com.benkhelifafarouk.vocabsnap.ui.theme.TextPrimary
import com.benkhelifafarouk.vocabsnap.ui.theme.TextSecondary
import com.benkhelifafarouk.vocabsnap.ui.tts.TtsController
import com.benkhelifafarouk.vocabsnap.ui.tts.TtsStatus
import kotlinx.coroutines.delay

/**
 * Reverso-style result card: primary translation with part of speech and noun grammar
 * hints, then context (examples, synonyms, nuance), pronunciation, Copy / Share / Save
 * actions and a shortcut into a 3-step review of this exact word.
 */
@Composable
fun TranslationResultCard(
    result: TranslateResultUi,
    savedWord: VocabWordEntity?,
    tts: TtsController,
    onToggleStar: (Long) -> Unit,
    onPractice: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var copied by remember(result.eventId) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1_800)
            copied = false
        }
    }

    val providerColor = when (result.provider) {
        TranslationProvider.OFFLINE_DICTIONARY -> Mint
        TranslationProvider.CONTEXT_PACK -> Sky
        TranslationProvider.ML_KIT_ON_DEVICE -> Lavender
    }
    val providerLabel = stringResource(
        when (result.provider) {
            TranslationProvider.OFFLINE_DICTIONARY -> R.string.provider_offline
            TranslationProvider.CONTEXT_PACK -> R.string.provider_context_pack
            TranslationProvider.ML_KIT_ON_DEVICE -> R.string.provider_mlkit
        },
    )
    val providerDescription = stringResource(
        when (result.provider) {
            TranslationProvider.OFFLINE_DICTIONARY -> R.string.provider_offline_desc
            TranslationProvider.CONTEXT_PACK -> R.string.provider_context_pack_desc
            TranslationProvider.ML_KIT_ON_DEVICE -> R.string.provider_mlkit_desc
        },
    )
    val starred = savedWord?.starred ?: false
    val savedWordId = result.savedWordId
    val targetIsRtl = result.targetLanguage == Languages.ARABIC
    val sourceIsRtl = result.sourceLanguage == Languages.ARABIC

    AppCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = SurfaceMid,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.result_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Mint,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.weight(1f),
                )
                SourceBadge(label = providerLabel, color = providerColor)
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DirectionalText(
                    text = result.word,
                    isRtl = sourceIsRtl,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                PosChip(partOfSpeech = result.partOfSpeech)
            }

            val noun = result.noun
            if (noun != null && !noun.isEmpty) {
                Spacer(Modifier.height(8.dp))
                NounHints(noun = noun)
            }

            Spacer(Modifier.height(8.dp))
            DirectionalText(
                text = result.translationArabic,
                isRtl = targetIsRtl,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.displayMedium,
                color = Mint,
                textAlign = TextAlign.Start,
            )

            val nuance = result.nuance
            if (!nuance.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                NuanceNote(nuance = nuance)
            }

            if (result.alternatives.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ChipSection(
                    label = stringResource(R.string.result_also_means),
                    chips = result.alternatives,
                    isRtl = targetIsRtl,
                    accent = Mint,
                )
            }
            if (result.synonyms.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                ChipSection(
                    label = stringResource(R.string.result_synonyms),
                    chips = result.synonyms,
                    isRtl = sourceIsRtl,
                    accent = Sky,
                )
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = OutlineVariant)
            Spacer(Modifier.height(14.dp))

            SectionLabel(
                icon = Icons.Rounded.Info,
                text = stringResource(R.string.result_context_title),
                accent = Mint,
            )
            Spacer(Modifier.height(10.dp))
            if (result.examples.isEmpty()) {
                Text(
                    text = stringResource(R.string.result_no_examples),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            } else {
                result.examples.take(2).forEachIndexed { index, example ->
                    if (index > 0) Spacer(Modifier.height(10.dp))
                    ExampleRow(
                        example = example,
                        sourceIsRtl = sourceIsRtl,
                        targetIsRtl = targetIsRtl,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = OutlineVariant)
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PronunciationButton(
                    label = stringResource(R.string.replay),
                    icon = Icons.Rounded.Refresh,
                    onClick = { tts.speak(result.word, result.sourceLanguage, slow = false) },
                    modifier = Modifier.weight(1f),
                )
                PronunciationButton(
                    label = stringResource(R.string.slow_pronunciation),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { tts.speak(result.word, result.sourceLanguage, slow = true) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionButton(
                    icon = if (copied) Icons.Rounded.Check else VocabIcons.Copy,
                    label = stringResource(
                        if (copied) R.string.result_action_copied else R.string.result_action_copy,
                    ),
                    accent = if (copied) Mint else TextPrimary,
                    selected = copied,
                    onClick = {
                        copyToClipboard(context, buildShareText(result))
                        copied = true
                    },
                    modifier = Modifier.weight(1f),
                )
                ActionButton(
                    icon = Icons.Rounded.Share,
                    label = stringResource(R.string.result_action_share),
                    accent = TextPrimary,
                    onClick = { shareText(context, buildShareText(result)) },
                    modifier = Modifier.weight(1f),
                )
                if (savedWordId != null) {
                    ActionButton(
                        icon = Icons.Rounded.Star,
                        label = stringResource(
                            if (starred) R.string.result_action_saved else R.string.result_action_save,
                        ),
                        accent = if (starred) Amber else TextPrimary,
                        selected = starred,
                        onClick = { onToggleStar(savedWordId) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            if (savedWordId != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Mint,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (result.isNew) {
                            stringResource(R.string.result_saved_new)
                        } else {
                            stringResource(R.string.result_saved_again, result.searchCount)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = Sky,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.result_reverse_not_saved),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
            when (tts.status) {
                TtsStatus.Unavailable -> {
                    Spacer(Modifier.height(8.dp))
                    TtsWarning(text = stringResource(R.string.tts_unavailable))
                }

                TtsStatus.LanguageUnavailable -> {
                    Spacer(Modifier.height(8.dp))
                    TtsWarning(text = stringResource(R.string.tts_language_unavailable))
                }

                else -> Unit
            }

            if (savedWordId != null) {
                Spacer(Modifier.height(14.dp))
                PracticeButton(onClick = { onPractice(savedWordId) })
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.practice_from_history_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = providerDescription,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

private fun buildShareText(result: TranslateResultUi): String = buildString {
    append(result.word).append(" — ").append(result.translationArabic)
    result.noun?.let { noun ->
        if (noun.hasArticle) append("\n").append(noun.article).append(' ').append(result.word)
        if (noun.hasPlural) append(" · ").append(noun.plural)
    }
    result.examples.take(2).forEach { example ->
        append("\n\n").append(example.source).append("\n").append(example.arabic)
    }
    append("\n\nvia LexiPulse")
}

private fun copyToClipboard(context: Context, text: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("LexiPulse", text))
    } catch (_: Throwable) {
        // Clipboard access is best-effort; never crash the result screen.
    }
}

private fun shareText(context: Context, text: String) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        // The localized context is not an Activity, so the chooser needs NEW_TASK.
        context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Throwable) {
        // No share target available – ignore.
    }
}

@Composable
private fun SourceBadge(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        contentColor = color,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun PosChip(partOfSpeech: PartOfSpeech) {
    val label = stringResource(
        when (partOfSpeech) {
            PartOfSpeech.NOUN -> R.string.pos_noun
            PartOfSpeech.VERB -> R.string.pos_verb
            PartOfSpeech.ADJECTIVE -> R.string.pos_adjective
            PartOfSpeech.ADVERB -> R.string.pos_adverb
            PartOfSpeech.PHRASE -> R.string.pos_phrase
            PartOfSpeech.PRONOUN -> R.string.pos_pronoun
            PartOfSpeech.PREPOSITION -> R.string.pos_preposition
            PartOfSpeech.CONJUNCTION -> R.string.pos_conjunction
            PartOfSpeech.INTERJECTION -> R.string.pos_interjection
            PartOfSpeech.OTHER -> R.string.pos_other
        },
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = Sky.copy(alpha = 0.12f),
        contentColor = Sky,
        border = BorderStroke(1.dp, Sky.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun NounHints(noun: NounInfo) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (noun.hasArticle) {
            GrammarPill(
                label = stringResource(R.string.result_article_label),
                value = noun.article.orEmpty(),
            )
        }
        GrammarPill(
            label = stringResource(R.string.result_plural_label),
            value = noun.plural ?: stringResource(R.string.result_no_plural),
        )
    }
}

@Composable
private fun GrammarPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceLow,
        border = BorderStroke(1.dp, OutlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Spacer(Modifier.width(6.dp))
            DirectionalText(
                text = value,
                isRtl = false,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NuanceNote(nuance: String) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Amber.copy(alpha = 0.14f),
            contentColor = Amber,
        ) {
            Text(
                text = stringResource(R.string.result_nuance),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = nuance,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary.copy(alpha = 0.86f),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ChipSection(
    label: String,
    chips: List<String>,
    isRtl: Boolean,
    accent: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            letterSpacing = 0.8.sp,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips.forEach { chip ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                ) {
                    DirectionalText(
                        text = chip,
                        isRtl = isRtl,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(icon: ImageVector, text: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun TtsWarning(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = Coral,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Coral,
        )
    }
}

@Composable
private fun ExampleRow(
    example: ExampleSentence,
    sourceIsRtl: Boolean,
    targetIsRtl: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 7.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Mint),
            )
            Spacer(Modifier.width(8.dp))
            DirectionalText(
                text = example.source,
                isRtl = sourceIsRtl,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(3.dp))
        DirectionalText(
            text = example.arabic,
            isRtl = targetIsRtl,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 13.dp),
        )
    }
}

@Composable
private fun PronunciationButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceHigh,
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, OutlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Mint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = TextPrimary,
    selected: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else SurfaceHigh,
        contentColor = accent,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.55f) else OutlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PracticeButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MintContainer.copy(alpha = 0.55f),
        contentColor = Mint,
        border = BorderStroke(1.dp, Mint.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = Mint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.practice_from_history),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Mint,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Mint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
