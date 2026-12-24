package com.benkhelifafarouk.vocabsnap.ui.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

data class SpeakRequest(
    val text: String,
    val languageTag: String,
    val slow: Boolean = false,
)

sealed interface TtsStatus {
    data object Initializing : TtsStatus
    data object Ready : TtsStatus

    /** The engine is missing/broken. */
    data object Unavailable : TtsStatus

    /** The engine works, but has no voice installed for the requested language. */
    data object LanguageUnavailable : TtsStatus
}

/**
 * Thin, crash-safe wrapper around Android TextToSpeech.
 * Normal speech is 1.0x; slow pronunciation is 0.7x, as required by the learning flow.
 */
class TtsController(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready: Boolean = false
    private var pending: SpeakRequest? = null

    var status: TtsStatus by mutableStateOf(TtsStatus.Initializing)
        private set

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { result ->
                if (result == TextToSpeech.SUCCESS) {
                    ready = true
                    status = TtsStatus.Ready
                    val request = pending
                    pending = null
                    if (request != null) speakNow(request)
                } else {
                    ready = false
                    pending = null
                    status = TtsStatus.Unavailable
                }
            }
        } catch (_: Throwable) {
            status = TtsStatus.Unavailable
        }
    }

    fun speak(text: String, languageTag: String, slow: Boolean = false) {
        val request = SpeakRequest(text = text.trim(), languageTag = languageTag, slow = slow)
        if (request.text.isEmpty()) return
        if (!ready) {
            pending = request
            return
        }
        speakNow(request)
    }

    private fun speakNow(request: SpeakRequest) {
        val engine = tts ?: return
        val locale = localeFor(request.languageTag)
        val languageResult = engine.setLanguage(locale)
        if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
            languageResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            status = TtsStatus.LanguageUnavailable
            return
        }
        status = TtsStatus.Ready
        engine.setSpeechRate(if (request.slow) SLOW_RATE else NORMAL_RATE)
        val speakResult = engine.speak(request.text, TextToSpeech.QUEUE_FLUSH, null, "vocab-snap")
        if (speakResult == TextToSpeech.ERROR) {
            status = TtsStatus.Unavailable
        }
    }

    fun shutdown() {
        ready = false
        pending = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        const val NORMAL_RATE = 1.0f
        const val SLOW_RATE = 0.7f

        fun localeFor(languageTag: String): Locale = when (languageTag) {
            "de" -> Locale.GERMANY
            "en" -> Locale.US
            "fr" -> Locale.FRANCE
            "es" -> Locale.forLanguageTag("es-ES")
            "it" -> Locale.ITALY
            "tr" -> Locale.forLanguageTag("tr-TR")
            "ar" -> Locale.forLanguageTag("ar")
            else -> Locale.forLanguageTag(languageTag)
        }
    }
}
