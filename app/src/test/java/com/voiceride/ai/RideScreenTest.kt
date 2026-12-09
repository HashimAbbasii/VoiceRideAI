package com.voiceride.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Made-up screens: the real Yango and inDrive layouts have not been captured yet.
class RideScreenTest {

    private val offer = listOf(
        "Saddar Bazaar, Rawalpindi",
        "2.5 km",
        "Blue Area, Islamabad",
        "PKR 450",
        "Accept",
    )

    private fun card(top: Int, lines: List<String>) =
        ScreenNode(children = lines.mapIndexed { i, line -> ScreenNode(listOf(line), top + i) })

    @Test
    fun readsAnOfferInScreenOrderWithoutButtons() {
        assertEquals(offer.dropLast(1), RideScreen.offer(offer))
    }

    @Test
    fun staysSilentWithoutAFare() {
        assertNull(RideScreen.offer(offer - "PKR 450"))
    }

    @Test
    fun staysSilentOnAnEarningsScreen() {
        assertNull(RideScreen.offer(listOf("Today's earnings", "Rs 2,300", "Completed orders")))
    }

    @Test
    fun keepsTheRidesOfAListApart() {
        val second = listOf("Faizabad Interchange", "4 km", "Bahria Town Phase 4", "PKR 450")
        val list = ScreenNode(children = listOf(card(0, offer), card(100, second)))
        assertEquals(listOf(offer.dropLast(1), second), RideScreen.rides(list))
    }

    @Test
    fun joinsTheBlocksOfASingleRide() {
        val screen = ScreenNode(children = listOf(card(0, offer.take(3)), card(100, offer.drop(3))))
        assertEquals(listOf(offer.dropLast(1)), RideScreen.rides(screen))
    }

    @Test
    fun readsEverythingWhenAsked() {
        assertEquals(listOf("Busy mode", "Rs 100"), RideScreen.all(listOf("Busy mode", "7", "Rs 100")))
    }

    @Test
    fun signatureIgnoresDistanceButNotFare() {
        val closer = offer.map { if (it == "2.5 km") "2.1 km" else it }
        val dearer = offer.map { if (it == "PKR 450") "PKR 500" else it }
        assertEquals(RideScreen.signature(offer), RideScreen.signature(closer))
        assertNotEquals(RideScreen.signature(offer), RideScreen.signature(dearer))
    }
}
