package com.voiceride.ai

import android.content.Context

/** One shared voice for the background services. Use from the main thread. */
object Announcer {

    private var shared: UrduVoice? = null
    private var readingRide = false

    val isBusy get() = shared?.isBusy == true

    fun say(context: Context, textId: Int) {
        say(context, Spoken.text(context, textId))
    }

    fun stop() {
        readingRide = false
        shared?.stop()
    }

    fun say(context: Context, text: String, interrupt: Boolean = true) {
        if (Speaker.isOff(context)) return
        if (interrupt) readingRide = false
        voice(context).speak(text, interrupt = interrupt)
    }

    /** Tells the driver the speaker was switched, so it is said even when switching off. */
    fun confirm(context: Context, textId: Int) {
        readingRide = false
        voice(context).speak(Spoken.text(context, textId))
    }

    fun ride(context: Context, text: String) {
        if (Speaker.isOff(context)) return
        voice(context).speak(text, interrupt = false)
        readingRide = true
    }

    /** A notification alert is said twice, but once and afterwards if a ride is being read. */
    fun alert(context: Context, textId: Int) {
        if (Speaker.isOff(context)) return
        val wait = readingRide && isBusy
        if (!wait) readingRide = false
        voice(context).speak(Spoken.text(context, textId), times =if (wait) 1 else 2, interrupt = !wait)
    }

    private fun voice(context: Context): UrduVoice = shared ?: UrduVoice(
        context.applicationContext,
        // Start afresh next time, for example after a voice has been installed.
        onUnavailable = { reset() },
        onError = { reset() },
    ).also { shared = it }

    private fun reset() {
        shared?.shutdown()
        shared = null
    }
}
