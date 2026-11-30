package com.hanzicanvas.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.hanzicanvas.app.model.SpeechDialect
import java.util.Locale

class TtsManager(
    context: Context,
    private val onStatusChange: (String?) -> Unit
) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var isLanguageReady: Boolean = false
    private var isInitializing: Boolean = false
    private var anyEngineInitialized: Boolean = false
    private var currentDialect: SpeechDialect = SpeechDialect.MANDARIN_CN
    private var pendingSpeech: Pair<String, Float>? = null
    private var initGeneration: Int = 0
    private val enginesToTry = ArrayDeque<String?>()
    private var activeEnginePackage: String? = null
    private var fallbackChineseEngine: String? = null
    private var usingFallbackRegion: Boolean = false

    init {
        startEngineDiscovery()
    }

    fun setDialect(dialect: SpeechDialect) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { setDialect(dialect) }
            return
        }
        if (dialect == currentDialect && isReady && isLanguageReady) return
        currentDialect = dialect

        val instance = tts
        if (instance != null && isReady) {
            if (configureChineseLanguage(instance, dialect, allowAnyChinese = false)) {
                isLanguageReady = true
                updateReadyStatus()
            } else {
                // Current engine lacks this dialect; check other installed engines
                startEngineDiscovery()
            }
        } else if (!isInitializing) {
            startEngineDiscovery()
        }
    }

    fun speak(text: String, speechRate: Float = 0.85f) {
        if (text.isBlank()) return
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { speak(text, speechRate) }
            return
        }

        if (!isReady) {
            pendingSpeech = text to speechRate
            if (!isInitializing) {
                startEngineDiscovery()
            }
            return
        }

        val instance = tts
        if (instance == null) {
            pendingSpeech = text to speechRate
            startEngineDiscovery()
            return
        }

        if (!isLanguageReady) {
            if (configureChineseLanguage(instance, currentDialect, allowAnyChinese = true)) {
                isLanguageReady = true
                updateReadyStatus()
            } else {
                pendingSpeech = text to speechRate
                startEngineDiscovery()
                return
            }
        }

        speakInternal(instance, text, speechRate, retryOnError = true)
    }

    fun retry() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { retry() }
            return
        }
        startEngineDiscovery()
    }

    fun refreshIfNeeded() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { refreshIfNeeded() }
            return
        }
        if (!isInitializing && (!isReady || !isLanguageReady)) {
            startEngineDiscovery()
        }
    }

    fun installVoiceData() {
        val enginePkg = activeEnginePackage
        if (!enginePkg.isNullOrBlank()) {
            val targeted = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                setPackage(enginePkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(targeted)) return
        }

        val generic = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(generic)) return

        openTtsSettings()
    }

    fun openTtsSettings() {
        val candidates = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStartActivity(intent)) return
        }
    }

    fun shutdown() {
        mainHandler.removeCallbacksAndMessages(null)
        initGeneration++
        isReady = false
        isLanguageReady = false
        isInitializing = false
        pendingSpeech = null
        enginesToTry.clear()
        shutdownCurrentInstance()
    }

    private fun startEngineDiscovery() {
        isReady = false
        isLanguageReady = false
        isInitializing = true
        anyEngineInitialized = false
        activeEnginePackage = null
        fallbackChineseEngine = null
        usingFallbackRegion = false
        enginesToTry.clear()
        enginesToTry.addLast(null) // System default TTS engine first
        initNextEngine()
    }

    private fun initNextEngine() {
        val gen = ++initGeneration
        shutdownCurrentInstance()

        if (enginesToTry.isEmpty()) {
            isInitializing = false
            isReady = false
            isLanguageReady = false
            pendingSpeech = null
            val message = if (anyEngineInitialized) {
                "Chinese TTS voice (${currentDialect.languageTag}) isn't installed on this tablet yet. Tap Install Voice or check TTS Settings."
            } else {
                "Text-to-Speech could not be initialized on this device. Check TTS Settings to enable a speech engine."
            }
            onStatusChange(message)
            return
        }

        val enginePkg = enginesToTry.removeFirst()
        val listener = TextToSpeech.OnInitListener { status ->
            mainHandler.post {
                if (gen != initGeneration) return@post
                handleInitResult(status, enginePkg, gen)
            }
        }

        try {
            tts = if (enginePkg == null) {
                TextToSpeech(appContext, listener)
            } else {
                TextToSpeech(appContext, listener, enginePkg)
            }
        } catch (_: Exception) {
            tts = null
            initNextEngine()
        }
    }

    private fun handleInitResult(status: Int, enginePkg: String?, gen: Int) {
        val instance = tts
        if (status != TextToSpeech.SUCCESS || instance == null) {
            initNextEngine()
            return
        }

        anyEngineInitialized = true
        activeEnginePackage = enginePkg ?: runCatching { instance.defaultEngine }.getOrNull()

        configureAudioAndListener(instance, gen)

        // Discover remaining installed TTS engines on the first probe (default engine)
        if (enginePkg == null) {
            val installedEngines = runCatching { instance.engines }.getOrNull().orEmpty()
            val defaultPkg = activeEnginePackage
            installedEngines
                .mapNotNull { it.name?.takeIf(String::isNotBlank) }
                .filter { it != defaultPkg }
                .sortedByDescending { it == GOOGLE_TTS_PACKAGE }
                .forEach { pkg ->
                    if (!enginesToTry.contains(pkg)) {
                        enginesToTry.addLast(pkg)
                    }
                }
        }

        if (configureChineseLanguage(instance, currentDialect, allowAnyChinese = usingFallbackRegion)) {
            isInitializing = false
            isReady = true
            isLanguageReady = true
            updateReadyStatus()

            val queued = pendingSpeech
            if (queued != null) {
                pendingSpeech = null
                speakInternal(instance, queued.first, queued.second, retryOnError = true)
            }
        } else {
            // Remember if this engine at least has another Chinese voice as a last-resort fallback
            if (!usingFallbackRegion && fallbackChineseEngine == null && hasAnyChineseVoice(instance)) {
                fallbackChineseEngine = activeEnginePackage
            }

            if (enginesToTry.isNotEmpty()) {
                initNextEngine()
            } else if (!usingFallbackRegion && fallbackChineseEngine != null) {
                usingFallbackRegion = true
                enginesToTry.addLast(fallbackChineseEngine)
                initNextEngine()
            } else if (!usingFallbackRegion && hasAnyChineseVoice(instance) &&
                configureChineseLanguage(instance, currentDialect, allowAnyChinese = true)
            ) {
                isInitializing = false
                isReady = true
                isLanguageReady = true
                updateReadyStatus()

                val queued = pendingSpeech
                if (queued != null) {
                    pendingSpeech = null
                    speakInternal(instance, queued.first, queued.second, retryOnError = true)
                }
            } else {
                // Keep the initialized instance so Install Voice / TTS Settings can target it
                isInitializing = false
                isReady = true
                isLanguageReady = false
                pendingSpeech = null
                onStatusChange(
                    "Chinese TTS voice (${currentDialect.languageTag}) isn't installed on this tablet yet. Tap Install Voice or check TTS Settings."
                )
            }
        }
    }

    private fun configureAudioAndListener(instance: TextToSpeech, gen: Int) {
        runCatching {
            instance.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }
        instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {}

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    if (gen == initGeneration) {
                        onStatusChange("Speech playback failed on this tablet. Tap Retry TTS or check TTS Settings.")
                    }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    if (gen == initGeneration) {
                        onStatusChange("Speech playback failed (error $errorCode). Tap Retry TTS or check TTS Settings.")
                    }
                }
            }
        })
    }

    private fun hasAnyChineseVoice(instance: TextToSpeech): Boolean {
        return findBestInstalledChineseVoice(instance, currentDialect, allowAnyChinese = true) != null ||
            candidateLocales(currentDialect, allowAnyChinese = true).any { locale ->
                runCatching { instance.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
            }
    }

    private fun configureChineseLanguage(
        instance: TextToSpeech,
        dialect: SpeechDialect,
        allowAnyChinese: Boolean
    ): Boolean {
        val bestVoice = findBestInstalledChineseVoice(instance, dialect, allowAnyChinese)
        if (bestVoice != null) {
            val voiceResult = runCatching { instance.setVoice(bestVoice) }.getOrDefault(TextToSpeech.ERROR)
            if (voiceResult == TextToSpeech.SUCCESS) {
                return true
            }
        }

        for (locale in candidateLocales(dialect, allowAnyChinese)) {
            val result = runCatching { instance.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (result >= TextToSpeech.LANG_AVAILABLE) {
                return true
            }
        }

        return false
    }

    private fun findBestInstalledChineseVoice(
        instance: TextToSpeech,
        dialect: SpeechDialect,
        allowAnyChinese: Boolean
    ): Voice? {
        val voices = runCatching { instance.voices }.getOrNull().orEmpty()
        if (voices.isEmpty()) return null

        val targetCountry = when (dialect) {
            SpeechDialect.MANDARIN_CN -> "CN"
            SpeechDialect.MANDARIN_TW -> "TW"
        }
        val targetScript = when (dialect) {
            SpeechDialect.MANDARIN_CN -> "Hans"
            SpeechDialect.MANDARIN_TW -> "Hant"
        }

        return voices
            .asSequence()
            .filter { voice ->
                val locale = voice.locale
                val lang = locale?.language?.lowercase(Locale.ROOT).orEmpty()
                val country = locale?.country?.uppercase(Locale.ROOT).orEmpty()
                val script = locale?.script.orEmpty()
                val isChinese = lang == "zh" || lang == "cmn" || lang == "zho"
                val notInstalled = voice.features
                    ?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true
                if (!isChinese || notInstalled) return@filter false

                if (allowAnyChinese) {
                    true
                } else {
                    country == targetCountry ||
                        country.isEmpty() ||
                        script.equals(targetScript, ignoreCase = true)
                }
            }
            .maxByOrNull { voice ->
                val locale = voice.locale
                val country = locale?.country?.uppercase(Locale.ROOT).orEmpty()
                val script = locale?.script.orEmpty()
                var score = 0
                if (country == targetCountry) score += 100
                else if (dialect == SpeechDialect.MANDARIN_TW && country == "HK") score += 40
                if (script.equals(targetScript, ignoreCase = true)) score += 30
                if (!voice.isNetworkConnectionRequired) score += 20
                score
            }
    }

    private fun candidateLocales(dialect: SpeechDialect, allowAnyChinese: Boolean): List<Locale> {
        val exact = when (dialect) {
            SpeechDialect.MANDARIN_CN -> listOf(
                Locale.SIMPLIFIED_CHINESE,
                Locale.forLanguageTag("zh-CN"),
                Locale.forLanguageTag("zh-Hans-CN"),
                Locale.forLanguageTag("cmn-Hans-CN"),
                Locale.forLanguageTag("cmn-CN"),
                Locale.CHINESE
            )

            SpeechDialect.MANDARIN_TW -> listOf(
                Locale.TRADITIONAL_CHINESE,
                Locale.forLanguageTag("zh-TW"),
                Locale.forLanguageTag("zh-Hant-TW"),
                Locale.forLanguageTag("cmn-Hant-TW"),
                Locale.CHINESE
            )
        }
        return if (allowAnyChinese) {
            exact + listOf(
                Locale.forLanguageTag("zh-HK"),
                Locale.SIMPLIFIED_CHINESE,
                Locale.TRADITIONAL_CHINESE
            )
        } else {
            exact
        }
    }

    private fun speakInternal(
        instance: TextToSpeech,
        text: String,
        speechRate: Float,
        retryOnError: Boolean
    ) {
        updateReadyStatus()
        instance.setSpeechRate(speechRate)
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val utteranceId = "hanzi_tts_${System.currentTimeMillis()}"
        val result = runCatching {
            instance.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (result == TextToSpeech.ERROR) {
            if (retryOnError) {
                pendingSpeech = text to speechRate
                startEngineDiscovery()
            } else {
                onStatusChange("Speech playback failed on this tablet. Tap Retry TTS or check TTS Settings.")
            }
        }
    }

    private fun updateReadyStatus() {
        val muted = (audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1) == 0
        if (muted) {
            onStatusChange("Device media volume is muted. Turn up media volume to hear speech.")
        } else {
            onStatusChange(null)
        }
    }

    private fun tryStartActivity(intent: Intent): Boolean {
        return try {
            appContext.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun shutdownCurrentInstance() {
        val current = tts
        tts = null
        if (current != null) {
            runCatching {
                current.stop()
                current.shutdown()
            }
        }
    }

    private companion object {
        const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
    }
}
