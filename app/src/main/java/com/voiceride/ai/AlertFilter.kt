package com.voiceride.ai

/**
 * Decides whether a Yango notification is worth speaking about. Permanent status
 * notifications and repeats stay silent, so the driver is not talked at all day.
 */
class AlertFilter(private val minGapMs: Long = 10_000L) {

    private val lastContent = HashMap<String, String>()
    private var lastAlert: Long? = null

    fun shouldAlert(key: String, content: String, ongoing: Boolean, urgent: Boolean, now: Long): Boolean {
        // An incoming-order screen may be "ongoing" but is marked as urgent.
        if (ongoing && !urgent) return false
        if (!urgent && lastContent.put(key, content) == content) return false
        if (lastAlert?.let { now - it < minGapMs } == true) return false
        lastAlert = now
        return true
    }

    /** A removed notification may come back with the same text and is then new again. */
    fun removed(key: String) {
        lastContent.remove(key)
    }
}
