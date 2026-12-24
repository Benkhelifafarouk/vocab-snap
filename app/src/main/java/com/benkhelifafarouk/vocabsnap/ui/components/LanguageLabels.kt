package com.benkhelifafarouk.vocabsnap.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.benkhelifafarouk.vocabsnap.R
import com.benkhelifafarouk.vocabsnap.domain.Languages

/** Native display name shown in language pickers (Deutsch, English, Français, …). */
fun languageNativeNameRes(language: String): Int = when (language) {
    Languages.GERMAN -> R.string.language_german
    Languages.ENGLISH -> R.string.language_english
    Languages.FRENCH -> R.string.language_french
    Languages.SPANISH -> R.string.language_spanish
    Languages.ITALIAN -> R.string.language_italian
    Languages.TURKISH -> R.string.language_turkish
    Languages.ARABIC -> R.string.language_arabic
    else -> R.string.language_english
}

/** Localized language name used inside sentences ("Type in French", error messages). */
fun languageNameRes(language: String): Int = when (language) {
    Languages.GERMAN -> R.string.source_german
    Languages.ENGLISH -> R.string.source_english
    Languages.FRENCH -> R.string.source_french
    Languages.SPANISH -> R.string.source_spanish
    Languages.ITALIAN -> R.string.source_italian
    Languages.TURKISH -> R.string.source_turkish
    Languages.ARABIC -> R.string.source_arabic
    else -> R.string.source_english
}

@Composable
fun languageNativeName(language: String): String = stringResource(languageNativeNameRes(language))

@Composable
fun languageName(language: String): String = stringResource(languageNameRes(language))
