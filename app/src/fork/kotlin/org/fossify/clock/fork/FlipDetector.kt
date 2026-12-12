package org.fossify.clock.fork

/**
 * Aubade fork: detects the phone being turned face down and kept so, from the z axis of gravity
 * (m/s², +9.8 screen up, -9.8 screen down). Free of Android types so it can be unit tested.
 *
 * The detector arms only after a face-up reading, so a phone already lying face down when the
 * alarm starts does not snooze at once. It fires once, after [holdMillis] of continuous face down.
 */
class FlipDetector(
    private val holdMillis: Long = DEFAULT_HOLD_MILLIS,
    private val smoothing: Float = 0f,
) {
    private var armed = false
    private var fired = false
    private var faceDownSince = NOT_DOWN
    private var filteredZ = Float.NaN

    val isArmed: Boolean
        get() = armed

    /** Feeds one reading; returns true exactly once, when the flip is confirmed. */
    fun onReading(z: Float, now: Long): Boolean {
        if (fired) return false
        filteredZ = if (filteredZ.isNaN() || smoothing == 0f) z else filteredZ * smoothing + z * (1 - smoothing)
        val value = filteredZ

        if (value > FACE_UP_Z) {
            armed = true
            faceDownSince = NOT_DOWN
            return false
        }
        if (!armed) return false

        when {
            value < FACE_DOWN_Z -> {
                if (faceDownSince == NOT_DOWN) faceDownSince = now
                if (now - faceDownSince >= holdMillis) {
                    fired = true
                    return true
                }
            }
            // Hysteresis: small wobbles around the threshold do not restart the count.
            value > FACE_DOWN_EXIT_Z -> faceDownSince = NOT_DOWN
        }
        return false
    }

    companion object {
        const val DEFAULT_HOLD_MILLIS = 1000L
        /** Screen at least ~30° above horizontal. */
        const val FACE_UP_Z = 4.9f
        /** Screen within ~35° of flat, facing down. */
        const val FACE_DOWN_Z = -8.0f
        const val FACE_DOWN_EXIT_Z = -6.5f
        private const val NOT_DOWN = -1L
    }
}
