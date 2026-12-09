package com.voiceride.ai

/**
 * Notices that the driver has taken a ride, so that the assistant keeps quiet until it is over.
 * The wording of the real trip screens has not been seen yet: these English phrases are guesses
 * to be corrected from a recording.
 */
class TripWatch(private val settleMs: Long = 10_000L) {

    var onTrip = false
        private set
    private var finishTappedAt: Long? = null

    /** A finish button was tapped and the screen after it has not been judged yet. */
    val isSettling get() = finishTappedAt != null

    fun tapped(label: String, now: Long) {
        if (onTrip && FINISH.matches(label.trim())) finishTappedAt = now
    }

    /** Call with the text and ride count of the ride app screen in front. */
    fun update(lines: List<String>, rideCount: Int, now: Long) {
        val settled = finishTappedAt?.let { now - it >= settleMs } == true
        when {
            lines.any { RATING.matches(it.trim()) } -> end()
            lines.any { TRIP.matches(it.trim()) } -> {
                onTrip = true
                // Still on the trip screen well after the tap, so the ride was not finished.
                if (settled) finishTappedAt = null
            }
            // A list of rides means the driver is back at home.
            rideCount >= 2 || settled -> end()
        }
    }

    fun end() {
        onTrip = false
        finishTappedAt = null
    }

    private companion object {
        const val FINISH_WORDS = "(?:complete|finish|end) (?:the )?(?:ride|trip|order)"
        val FINISH = Regex(FINISH_WORDS, RegexOption.IGNORE_CASE)
        val TRIP = Regex(
            "i['’]?ve arrived|i have arrived|i['’]?m here|arrived|start (?:the )?(?:ride|trip)|" +
                "waiting for (?:the )?passenger|go(?:ing)? to pick ?up|$FINISH_WORDS",
            RegexOption.IGNORE_CASE,
        )
        val RATING = Regex(
            "(?:rate (?:the |your )?passenger|how was (?:the|your) (?:ride|trip|passenger)).*",
            RegexOption.IGNORE_CASE,
        )
    }
}
