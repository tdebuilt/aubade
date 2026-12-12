package org.fossify.clock.fork

/**
 * Aubade fork: press-and-hold logic of the Stop button, kept free of Android types so it can be
 * unit tested. Times are monotonic milliseconds (SystemClock.uptimeMillis in the view).
 */
class HoldGesture(val holdMillis: Long) {
    init {
        require(holdMillis > 0) { "holdMillis must be positive" }
    }

    private var pressedAt = NOT_PRESSED
    var isCompleted = false
        private set

    val isPressed: Boolean
        get() = pressedAt != NOT_PRESSED

    fun press(now: Long) {
        if (isCompleted) return
        pressedAt = now
    }

    /** Releasing before [holdMillis] cancels the gesture; nothing happens. */
    fun release() {
        pressedAt = NOT_PRESSED
    }

    /** Progress between 0 and 1 while pressed, 1 once completed, 0 otherwise. */
    fun progress(now: Long): Float = when {
        isCompleted -> 1f
        !isPressed -> 0f
        else -> ((now - pressedAt).toFloat() / holdMillis).coerceIn(0f, 1f)
    }

    /** Returns true exactly once, on the first tick at or after [holdMillis] of continuous press. */
    fun tick(now: Long): Boolean {
        if (isCompleted || !isPressed) return false
        if (now - pressedAt >= holdMillis) {
            isCompleted = true
            pressedAt = NOT_PRESSED
            return true
        }
        return false
    }

    /** Completes at once (accessibility action), returns false if it already was. */
    fun complete(): Boolean {
        if (isCompleted) return false
        isCompleted = true
        pressedAt = NOT_PRESSED
        return true
    }

    private companion object {
        const val NOT_PRESSED = -1L
    }
}
