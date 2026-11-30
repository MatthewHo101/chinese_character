package com.hanzicanvas.app.util

import android.content.Context
import android.speech.tts.TextToSpeech
import com.hanzicanvas.app.model.SpeechDialect
import java.util.Locale

class TtsManager(
    context: Context,
    private val onStatusChange: (String?) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady: Boolean = false
    private var currentDialect: SpeechDialect = SpeechDialect.MANDARIN_CN

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            applyDialect(currentDialect)
        } else {
            isReady = false
            onStatusChange("Text-to-Speech could not be initialized on this device.")
        }
    }

    fun setDialect(dialect: SpeechDialect) {
        currentDialect = dialect
        if (isReady) {
            applyDialect(dialect)
        }
    }

    private fun applyDialect(dialect: SpeechDialect) {
        val locale = Locale.forLanguageTag(dialect.languageTag)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            onStatusChange("Chinese TTS voice (${dialect.languageTag}) isn't installed in Android Settings yet.")
        } else {
            onStatusChange(null)
        }
    }

    fun speak(text: String, speechRate: Float = 0.85f) {
        if (!isReady || text.isBlank()) return
        tts?.setSpeechRate(speechRate)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hanzi_tts_${System.currentTimeMillis()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
