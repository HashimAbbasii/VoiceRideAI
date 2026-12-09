package com.voiceride.ai

/** The ride apps the assistant listens to. */
enum class RideApp(val packageName: String, val alert: Int) {
    YANGO("com.yango.driver", R.string.yango_alert),
    INDRIVE("sinet.startup.inDriver", R.string.indrive_alert);

    companion object {
        fun of(packageName: CharSequence?): RideApp? =
            entries.firstOrNull { it.packageName == packageName?.toString() }
    }
}
