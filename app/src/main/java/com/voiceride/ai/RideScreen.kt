package com.voiceride.ai

/** One element of a screen: its own text lines, where it is, and what it contains. */
class ScreenNode(
    val lines: List<String> = emptyList(),
    val top: Int = 0,
    val left: Int = 0,
    val children: List<ScreenNode> = emptyList(),
) {
    /** All text in this part of the screen, top to bottom. */
    fun text(): List<String> {
        val found = mutableListOf<ScreenNode>()
        fun collect(node: ScreenNode) {
            if (node.lines.isNotEmpty()) found.add(node)
            node.children.forEach(::collect)
        }
        collect(this)
        return found.sortedWith(compareBy({ it.top }, { it.left })).flatMap { it.lines }
    }
}

/**
 * Chooses what to read out from a ride app screen.
 * Lines are spoken as written. Nothing is labelled pickup or destination, because the layout of
 * the real offer screens is not known yet.
 */
object RideScreen {

    /**
     * Each ride on the screen separately, top first. A ride is the smallest part of the screen
     * that by itself looks like an offer, so the cards of a list are not mixed together.
     */
    fun rides(node: ScreenNode): List<List<String>> {
        val inside = node.children.flatMap(::rides)
        if (inside.isNotEmpty()) return inside
        return listOfNotNull(offer(node.text()))
    }

    /** The lines to read if they look like a ride offer, otherwise null. */
    fun offer(lines: List<String>): List<String>? {
        if (lines.none(::isMoney) || lines.none(::isTrip) || lines.count(::isPlace) < 2) return null
        return withoutEchoes(lines.filter { isMoney(it) || isTrip(it) || isPlace(it) }).take(OFFER_LINES)
    }

    /** Everything readable, for when the driver asks. */
    fun all(lines: List<String>): List<String> =
        withoutEchoes(lines.filter { isMoney(it) || isTrip(it) || it.count(Char::isLetter) >= 2 })
            .take(ALL_LINES)

    /** Stays the same while countdowns and distances tick, but changes with the places or the fare. */
    fun signature(offer: List<String>): String {
        val places = offer.filter(::isPlace).map { line -> line.filterNot(Char::isDigit) }
        val amounts = offer.flatMap { line -> MONEY.findAll(line).map { it.value }.toList() }
        return (places + amounts).joinToString("|")
    }

    // Only a line repeated straight away: the same fare or distance further down is real.
    private fun withoutEchoes(lines: List<String>) =
        lines.filterIndexed { i, line -> i == 0 || line != lines[i - 1] }

    private fun isMoney(line: String) = MONEY.containsMatchIn(line)

    private fun isTrip(line: String) = TRIP.containsMatchIn(line)

    private fun isPlace(line: String) =
        !isMoney(line) && !isTrip(line) && !BUTTON.containsMatchIn(line) &&
            line.length >= 8 && line.count(Char::isLetter) >= 6

    private val MONEY = Regex(
        """(?:\b(?:rs|pkr)\.?|₨|روپے)\s?\d[\d,]*|\d[\d,]*\s?(?:(?:rs|pkr)\b|₨|روپے)""",
        RegexOption.IGNORE_CASE,
    )
    private val TRIP = Regex(
        """\d+(?:[.,]\d+)?\s?(?:(?:km|mins?|minutes?|m)\b|کلومیٹر|منٹ)""",
        RegexOption.IGNORE_CASE,
    )
    private val BUTTON = Regex(
        """^(?:accept|decline|skip|reject|close|cancel|offer your)\b""",
        RegexOption.IGNORE_CASE,
    )

    private const val OFFER_LINES = 12
    private const val ALL_LINES = 25
}
