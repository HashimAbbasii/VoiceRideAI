package com.voiceride.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RideQueueTest {

    private fun ride(place: String) = listOf("$place Road, Lahore", "2 km", "Model Town Park", "Rs 300")

    private val first = ride("Ferozepur")
    private val second = ride("Multan")

    @Test
    fun readsEveryRideOnceTopFirst() {
        val queue = RideQueue()
        val list = listOf(first, second)
        assertEquals(first, queue.next(list, 0))
        assertEquals(second, queue.next(list, 1_000))
        assertNull(queue.next(list, 2_000))
    }

    @Test
    fun readsARideThatArrivesLater() {
        val queue = RideQueue()
        queue.next(listOf(first), 0)
        assertEquals(second, queue.next(listOf(second, first), 1_000))
    }

    @Test
    fun cutsOffARideThatIsNoLongerInFront() {
        val queue = RideQueue()
        queue.next(listOf(first), 0)
        assertFalse(queue.update(listOf(second), 700))
        assertTrue(queue.update(listOf(second), 1_400))
        assertEquals(second, queue.next(listOf(second), 1_400))
    }

    @Test
    fun toleratesABrieflyEmptyScreen() {
        val queue = RideQueue()
        queue.next(listOf(first), 0)
        assertFalse(queue.update(emptyList(), 700))
        assertFalse(queue.update(listOf(first), 1_400))
        assertFalse(queue.update(emptyList(), 2_100))
    }

    @Test
    fun startsFromTheTopAfterRestart() {
        val queue = RideQueue()
        queue.next(listOf(first), 0)
        queue.restart()
        assertEquals(first, queue.next(listOf(first), 1_000))
    }
}
