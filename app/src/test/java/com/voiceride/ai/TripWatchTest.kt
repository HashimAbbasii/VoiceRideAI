package com.voiceride.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripWatchTest {

    private fun onTrip() = TripWatch(settleMs = 100).apply { update(listOf("I've arrived"), 0, 0) }

    @Test
    fun goesQuietOnATripScreen() {
        assertTrue(onTrip().onTrip)
    }

    @Test
    fun anOfferIsNotATrip() {
        val watch = TripWatch()
        watch.update(listOf("Saddar Bazaar", "PKR 450", "Accept"), 1, 0)
        assertFalse(watch.onTrip)
    }

    @Test
    fun staysQuietWhileTheMapShows() {
        val watch = onTrip()
        watch.update(listOf("Main Boulevard"), 0, 500)
        assertTrue(watch.onTrip)
    }

    @Test
    fun endsAfterTheFinishButton() {
        val watch = onTrip()
        watch.tapped("Complete ride", 10)
        watch.update(listOf("Online"), 0, 50)
        assertTrue(watch.onTrip)
        watch.update(listOf("Online"), 0, 200)
        assertFalse(watch.onTrip)
    }

    @Test
    fun carriesOnIfTheRideWasNotFinished() {
        val watch = onTrip()
        watch.tapped("Complete ride", 10)
        watch.update(listOf("Complete ride"), 0, 200)
        watch.update(listOf("Main Boulevard"), 0, 900)
        assertTrue(watch.onTrip)
    }

    @Test
    fun endsAtTheRideListOrRating() {
        val list = onTrip()
        list.update(emptyList(), 2, 500)
        assertFalse(list.onTrip)
        val rating = onTrip()
        rating.update(listOf("Rate your passenger"), 0, 500)
        assertFalse(rating.onTrip)
    }
}
