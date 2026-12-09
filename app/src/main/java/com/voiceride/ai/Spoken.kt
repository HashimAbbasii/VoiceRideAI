package com.voiceride.ai

import android.content.Context
import android.speech.tts.Voice

/** The voice picked on the home screen. */
object VoiceChoice {

    fun name(context: Context): String? = prefs(context).getString("name", null)

    fun isHindi(context: Context) = prefs(context).getString("language", null) == "hi"

    fun save(context: Context, voice: Voice) {
        prefs(context).edit()
            .putString("name", voice.name)
            .putString("language", voice.locale.language)
            .apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences("voice", Context.MODE_PRIVATE)
}

/**
 * What to say, in the script that suits the chosen voice. The Hindi sentences use everyday
 * words that an Urdu speaker understands.
 */
object Spoken {

    private val hindi = mapOf(
        R.string.yango_alert to R.string.yango_alert_hi,
        R.string.indrive_alert to R.string.indrive_alert_hi,
        R.string.test_alert to R.string.test_alert_hi,
        R.string.spoken_ready to R.string.spoken_ready_hi,
        R.string.spoken_setup to R.string.spoken_setup_hi,
        R.string.sample_ride to R.string.sample_ride_hi,
        R.string.ride_intro to R.string.ride_intro_hi,
        R.string.speaker_on to R.string.speaker_on_hi,
        R.string.speaker_off to R.string.speaker_off_hi,
        R.string.screen_intro to R.string.screen_intro_hi,
        R.string.screen_empty to R.string.screen_empty_hi,
        R.string.open_ride_app to R.string.open_ride_app_hi,
    )

    fun text(context: Context, id: Int): String =
        context.getString(if (VoiceChoice.isHindi(context)) hindi[id] ?: id else id)

    /** Screen lines after an introduction. A Hindi voice cannot read Urdu script. */
    fun lines(context: Context, intro: Int, lines: List<String>): String {
        val useHindi = VoiceChoice.isHindi(context) && lines.none(::hasUrdu)
        val opening = context.getString(if (useHindi) hindi[intro] ?: intro else intro)
        return opening + " " + lines.joinToString(if (useHindi) "। " else "۔ ")
    }

    fun hasUrdu(text: String) = text.any { it in '؀'..'ۿ' && it.isLetter() }

    fun hasHindi(text: String) = text.any { it in 'ऀ'..'ॿ' }
}
