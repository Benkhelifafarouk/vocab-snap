package com.benkhelifafarouk.vocabsnap.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.benkhelifafarouk.vocabsnap.BuildConfig
import com.benkhelifafarouk.vocabsnap.R
import com.benkhelifafarouk.vocabsnap.data.UserSettings
import com.benkhelifafarouk.vocabsnap.domain.Languages
import com.benkhelifafarouk.vocabsnap.domain.QuizPromptPolicy
import com.benkhelifafarouk.vocabsnap.ui.components.AppCard
import com.benkhelifafarouk.vocabsnap.ui.components.BrandMark
import com.benkhelifafarouk.vocabsnap.ui.icons.VocabIcons
import com.benkhelifafarouk.vocabsnap.ui.theme.Amber
import com.benkhelifafarouk.vocabsnap.ui.theme.Lavender
import com.benkhelifafarouk.vocabsnap.ui.theme.Mint
import com.benkhelifafarouk.vocabsnap.ui.theme.MintContainer
import com.benkhelifafarouk.vocabsnap.ui.theme.OnMintContainer
import com.benkhelifafarouk.vocabsnap.ui.theme.OutlineVariant
import com.benkhelifafarouk.vocabsnap.ui.theme.Sky
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceHigh
import com.benkhelifafarouk.vocabsnap.ui.theme.SurfaceLow
import com.benkhelifafarouk.vocabsnap.ui.theme.TextPrimary
import com.benkhelifafarouk.vocabsnap.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onLanguageChange: (String) -> Unit,
    onThresholdChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(16.dp))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                SectionHeader(
                    icon = VocabIcons.Language,
                    title = stringResource(R.string.settings_language_title),
                    accent = Sky,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_language_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(12.dp))
                LanguageOption(
                    tag = Languages.ENGLISH,
                    shortLabel = stringResource(R.string.language_short_en),
                    nativeName = stringResource(R.string.language_english),
                    selected = settings.languageTag == Languages.ENGLISH,
                    accent = Sky,
                    onClick = { onLanguageChange(Languages.ENGLISH) },
                )
                Spacer(Modifier.height(8.dp))
                LanguageOption(
                    tag = Languages.GERMAN,
                    shortLabel = stringResource(R.string.language_short_de),
                    nativeName = stringResource(R.string.language_german),
                    selected = settings.languageTag == Languages.GERMAN,
                    accent = Amber,
                    onClick = { onLanguageChange(Languages.GERMAN) },
                )
                Spacer(Modifier.height(8.dp))
                LanguageOption(
                    tag = Languages.ARABIC,
                    shortLabel = stringResource(R.string.language_short_ar),
                    nativeName = stringResource(R.string.language_arabic),
                    selected = settings.languageTag == Languages.ARABIC,
                    accent = Mint,
                    onClick = { onLanguageChange(Languages.ARABIC) },
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                SectionHeader(
                    icon = Icons.Rounded.CheckCircle,
                    title = stringResource(R.string.settings_quiz_title),
                    accent = Lavender,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_quiz_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuizPromptPolicy.THRESHOLD_OPTIONS.forEach { option ->
                        ThresholdOption(
                            value = option,
                            selected = settings.quizThreshold == option,
                            onClick = { onThresholdChange(option) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_quiz_current, settings.quizThreshold),
                    style = MaterialTheme.typography.labelMedium,
                    color = Mint,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.settings_quiz_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                SectionHeader(
                    icon = Icons.Rounded.PlayArrow,
                    title = stringResource(R.string.settings_audio_title),
                    accent = Amber,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_audio_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoPill(
                        icon = Icons.Rounded.PlayArrow,
                        label = stringResource(R.string.replay) + " · 1.0×",
                        accent = Mint,
                    )
                    InfoPill(
                        icon = Icons.Rounded.PlayArrow,
                        label = stringResource(R.string.slow_pronunciation),
                        accent = Amber,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                SectionHeader(
                    icon = VocabIcons.Language,
                    title = stringResource(R.string.settings_sources_title),
                    accent = Sky,
                )
                Spacer(Modifier.height(12.dp))
                SourceRow(
                    icon = Icons.Rounded.CheckCircle,
                    accent = Mint,
                    title = stringResource(R.string.provider_offline),
                    desc = stringResource(R.string.settings_sources_offline_desc),
                )
                Spacer(Modifier.height(10.dp))
                SourceRow(
                    icon = Icons.Rounded.Info,
                    accent = Sky,
                    title = stringResource(R.string.provider_context_pack),
                    desc = stringResource(R.string.settings_sources_context_desc),
                )
                Spacer(Modifier.height(10.dp))
                SourceRow(
                    icon = Icons.Rounded.PlayArrow,
                    accent = Lavender,
                    title = stringResource(R.string.provider_mlkit),
                    desc = stringResource(R.string.settings_sources_mlkit_desc),
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = OutlineVariant)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_sources_remote_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = Mint,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = OutlineVariant)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Amber.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = Amber,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_offline_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_offline_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.settings_license),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SourceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    desc: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accent: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LanguageOption(
    tag: String,
    shortLabel: String,
    nativeName: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MintContainer.copy(alpha = 0.65f) else SurfaceLow,
        contentColor = if (selected) OnMintContainer else TextPrimary,
        border = BorderStroke(1.dp, if (selected) Mint.copy(alpha = 0.7f) else OutlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(11.dp))
            Text(
                text = nativeName,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun ThresholdOption(
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MintContainer else SurfaceHigh,
        contentColor = if (selected) Mint else TextSecondary,
        border = BorderStroke(1.dp, if (selected) Mint.copy(alpha = 0.7f) else OutlineVariant),
    ) {
        Box(
            modifier = Modifier.padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun InfoPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.12f),
        contentColor = accent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
