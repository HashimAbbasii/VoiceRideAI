package com.voiceride.ai

import android.content.Context

/** The speaker switch, remembered across restarts. */
object Speaker {

    fun isOff(context: Context) = prefs(context).getBoolean("off", false)

    fun setOff(context: Context, off: Boolean) {
        prefs(context).edit().putBoolean("off", off).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences("speaker", Context.MODE_PRIVATE)
}

/** What the screen reader knows, for the notification listener. Use from the main thread. */
object DriveState {

    var onTrip = false
    var isRideAppInFront: () -> Boolean = { false }
}
