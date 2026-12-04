package com.juguito.juguitoreader.ui.physicalsession

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PhysicalReadingClockTest {
    @Test
    fun `paused and background time are excluded across multiple runs`() {
        val running = PhysicalReadingClock().withRunning(true, 1_000)
        val paused = running.withRunning(false, 3_000)
        assertFalse(paused.isRunning)
        assertEquals(2_000L, paused.elapsedAt(10_000))

        val resumed = paused.withRunning(true, 10_000)
        val finished = resumed.withRunning(false, 13_500)
        assertEquals(5_500L, finished.elapsedAt(20_000))
    }

    @Test
    fun `repeated visibility events do not reset or add time`() {
        val running = PhysicalReadingClock().withRunning(true, 1_000).withRunning(true, 2_000)
        val paused = running.withRunning(false, 4_000).withRunning(false, 5_000)
        assertEquals(3_000L, paused.elapsedAt(20_000))
    }
}
