package com.voiceride.ai

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale

/**
 * Urdu text-to-speech. Tries the phone's default engine first, then Google's.
 * Anything said before the voice is ready is spoken once it is. Use from the main thread.
 */
class UrduVoice(
    private val context: Context,
    private val onReady: (engine: String) -> Unit = {},
    private val onUnavailable: () -> Unit = {},
    private val onError: () -> Unit = {},
    private val onSpeaking: (Boolean) -> Unit = {},
) {
    private val handler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private val pending = mutableListOf<Pair<String, Int>>()

    var isReady = false
        private set

    /** Speaking now, or still waiting for the voice in order to speak. */
    val isBusy get() = pending.isNotEmpty() || tts?.isSpeaking == true

    init {
        load(engine = null)
    }

    /** With [interrupt] false the text waits for whatever is already being said. */
    fun speak(text: String, times: Int = 1, interrupt: Boolean = true) {
        val voice = tts
        if (!isReady || voice == null) {
            if (interrupt) pending.clear()
            pending.add(text to times)
            return
        }
        choose(voice, text)
        val mode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        voice.speak(text, mode, null, "say-1")
        for (i in 2..times) {
            voice.playSilentUtterance(PAUSE_MS, TextToSpeech.QUEUE_ADD, "pause-$i")
            voice.speak(text, TextToSpeech.QUEUE_ADD, null, "say-$i")
        }
    }

    fun stop() {
        pending.clear()
        tts?.stop()
    }

    /**
     * The installed Urdu and Hindi voices. Voices that need the internet are left out, so that
     * addresses are not sent off the phone.
     */
    fun options(): List<Voice> = tts?.voices.orEmpty()
        .filter { it.locale.language == "ur" || it.locale.language == "hi" }
        .filter { !it.isNetworkConnectionRequired }
        .filter { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
        .sortedWith(compareBy({ it.locale.language }, { it.name }))

    // The script decides the language; text in neither goes to the chosen voice.
    private fun choose(engine: TextToSpeech, text: String) {
        val hindi = Spoken.hasHindi(text) || (!Spoken.hasUrdu(text) && VoiceChoice.isHindi(context))
        val language = if (hindi) "hi" else "ur"
        val saved = VoiceChoice.name(context)
        val match = engine.voices?.firstOrNull { it.name == saved && it.locale.language == language }
        if (match != null) {
            engine.voice = match
        } else {
            engine.language = Locale.forLanguageTag(if (hindi) "hi-IN" else "ur-PK")
        }
    }

    fun shutdown() {
        isReady = false
        pending.clear()
        tts?.shutdown()
        tts = null
    }

    private fun load(engine: String?) {
        var created: TextToSpeech? = null
        val onInit = TextToSpeech.OnInitListener { result ->
            // Posted so that "created" is assigned even if init reports back immediately.
            handler.post {
                val current = created ?: return@post
                if (current !== tts) return@post
                val hasUrdu = result == TextToSpeech.SUCCESS &&
                    current.setLanguage(Locale.forLanguageTag("ur-PK")) >= TextToSpeech.LANG_AVAILABLE
                when {
                    hasUrdu -> ready(current, engine ?: current.defaultEngine)
                    engine == null -> {
                        current.shutdown()
                        load(GOOGLE_ENGINE)
                    }
                    else -> onUnavailable()
                }
            }
        }
        created = TextToSpeech(context, onInit, engine)
        tts = created
    }

    private fun ready(voice: TextToSpeech, engine: String) {
        voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) {
                handler.post { onSpeaking(true) }
            }

            override fun onDone(utteranceId: String) {
                handler.post { onSpeaking(false) }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) {
                handler.post {
                    onSpeaking(false)
                    this@UrduVoice.onError()
                }
            }
        })
        isReady = true
        onReady(engine)
        pending.forEach { (text, times) -> speak(text, times, interrupt = false) }
        pending.clear()
    }

    private companion object {
        const val GOOGLE_ENGINE = "com.google.android.tts"
        const val PAUSE_MS = 1200L
    }
}
