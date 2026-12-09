package com.voiceride.ai

/**
 * Reads the rides in front of the driver one after another, top first, each once. A ride that is
 * no longer in front is not read, and if it is being read at that moment it is cut off.
 */
class RideQueue(private val forgetMs: Long = 60_000L) {

    private val read = HashMap<String, Long>()
    private var current: String? = null
    private var misses = 0

    /**
     * Call with the rides on screen now. True when the ride being read has left the screen.
     * It must be missing twice running, as a screen can be briefly empty while it redraws.
     */
    fun update(rides: List<List<String>>, now: Long): Boolean {
        val onScreen = rides.map(RideScreen::signature).toSet()
        read.entries.removeAll { it.key !in onScreen && now - it.value >= forgetMs }
        onScreen.forEach { if (it in read) read[it] = now }

        val reading = current ?: return false
        if (reading in onScreen) {
            misses = 0
            return false
        }
        if (++misses < 2) return false
        // Not heard to the end, so read it if it comes back.
        read.remove(reading)
        current = null
        return true
    }

    /** The next ride to read, if any is left. Call only when the voice is free. */
    fun next(rides: List<List<String>>, now: Long): List<String>? {
        current = null
        val ride = rides.firstOrNull { RideScreen.signature(it) !in read } ?: return null
        val signature = RideScreen.signature(ride)
        read[signature] = now
        current = signature
        misses = 0
        return ride
    }

    /** Forget what has been read, so that reading starts again from the top. */
    fun restart() {
        read.clear()
        current = null
    }
}
