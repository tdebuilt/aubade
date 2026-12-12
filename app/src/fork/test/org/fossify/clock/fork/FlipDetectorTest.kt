package org.fossify.clock.fork

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlipDetectorTest {
    private val up = 9.7f
    private val down = -9.7f

    /** Feeds [z] every 100 ms from [from] to [to] included; returns the times at which it fired. */
    private fun FlipDetector.feed(z: Float, from: Long, to: Long): List<Long> =
        (from..to step 100).filter { onReading(z, it) }

    @Test
    fun faceUpThenDownForOneSecondFiresOnce() {
        val d = FlipDetector()
        assertTrue(d.feed(up, 0, 500).isEmpty())
        assertEquals(listOf(1600L), d.feed(down, 600, 3000))
    }

    @Test
    fun alreadyFaceDownAtStartDoesNotFire() {
        val d = FlipDetector()
        assertTrue(d.feed(down, 0, 10_000).isEmpty())
        assertFalse(d.isArmed)
    }

    @Test
    fun pickedUpThenTurnedOverFires() {
        val d = FlipDetector()
        d.feed(down, 0, 2000)
        d.feed(up, 2100, 2500)
        assertEquals(listOf(3600L), d.feed(down, 2600, 5000))
    }

    @Test
    fun briefFlipDoesNotFire() {
        val d = FlipDetector()
        d.feed(up, 0, 500)
        assertTrue(d.feed(down, 600, 1400).isEmpty())
        assertTrue(d.feed(up, 1500, 2000).isEmpty())
    }

    @Test
    fun heldInHandUprightDoesNotFire() {
        val d = FlipDetector()
        d.feed(up, 0, 500)
        assertTrue(d.feed(0.5f, 600, 10_000).isEmpty())
    }

    @Test
    fun wobbleNearThresholdKeepsCounting() {
        val d = FlipDetector()
        d.feed(up, 0, 500)
        d.feed(down, 600, 1000)
        d.feed(-7.2f, 1100, 1200) // between exit and entry thresholds: keeps the start time
        assertEquals(listOf(1600L), d.feed(down, 1300, 2000))
    }

    @Test
    fun liftingOffRestartsTheCount() {
        val d = FlipDetector()
        d.feed(up, 0, 500)
        d.feed(down, 600, 1200)
        d.feed(-3f, 1300, 1300) // tilted up: count restarts
        assertEquals(listOf(2400L), d.feed(down, 1400, 3000))
    }

    @Test
    fun smoothedAccelerometerIgnoresShakes() {
        val d = FlipDetector(smoothing = 0.8f)
        d.feed(up, 0, 1000)
        // Single spikes towards face down while lying face up.
        for (t in 1100L..3000L step 100) assertFalse(d.onReading(if (t % 500 == 0L) down else up, t))
    }
}
