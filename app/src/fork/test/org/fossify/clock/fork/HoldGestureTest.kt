package org.fossify.clock.fork

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldGestureTest {
    private val hold = HoldGesture(1000)

    @Test
    fun fullHoldCompletesOnce() {
        hold.press(0)
        assertFalse(hold.tick(999))
        assertTrue(hold.tick(1000))
        assertFalse(hold.tick(1500))
        assertTrue(hold.isCompleted)
    }

    @Test
    fun earlyReleaseDoesNothing() {
        hold.press(0)
        assertFalse(hold.tick(600))
        hold.release()
        assertFalse(hold.tick(2000))
        assertFalse(hold.isCompleted)
        assertEquals(0f, hold.progress(2000), 0f)
    }

    @Test
    fun secondPressStartsFromZero() {
        hold.press(0)
        hold.release()
        hold.press(5000)
        assertFalse(hold.tick(5900))
        assertEquals(0.9f, hold.progress(5900), 0.001f)
        assertTrue(hold.tick(6000))
    }

    @Test
    fun progressIsClamped() {
        hold.press(100)
        assertEquals(0f, hold.progress(50), 0f)
        assertEquals(0.5f, hold.progress(600), 0.001f)
        assertEquals(1f, hold.progress(5000), 0f)
    }

    @Test
    fun noTickWithoutPress() {
        assertFalse(hold.tick(10_000))
        assertFalse(hold.isPressed)
    }

    @Test
    fun accessibilityCompletesOnce() {
        assertTrue(hold.complete())
        assertFalse(hold.complete())
        hold.press(0)
        assertFalse(hold.tick(5000))
        assertEquals(1f, hold.progress(0), 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroHoldIsRejected() {
        HoldGesture(0)
    }
}
