package com.voiceride.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertFilterTest {

    private val filter = AlertFilter(minGapMs = 10_000)

    private fun alert(content: String, now: Long, ongoing: Boolean = false, urgent: Boolean = false) =
        filter.shouldAlert("key", content, ongoing, urgent, now)

    @Test
    fun newNotificationAlerts() {
        assertTrue(alert("a", 0))
    }

    @Test
    fun permanentStatusNotificationIsSilent() {
        assertFalse(alert("online", 0, ongoing = true))
    }

    @Test
    fun urgentOngoingNotificationAlerts() {
        assertTrue(alert("order", 0, ongoing = true, urgent = true))
    }

    @Test
    fun sameTextAgainIsSilentUntilRemoved() {
        assertTrue(alert("a", 0))
        assertFalse(alert("a", 60_000))
        filter.removed("key")
        assertTrue(alert("a", 120_000))
    }

    @Test
    fun alertsAreNotStackedClosely() {
        assertTrue(alert("a", 0))
        assertFalse(alert("b", 5_000))
        assertTrue(alert("c", 15_000))
    }
}
