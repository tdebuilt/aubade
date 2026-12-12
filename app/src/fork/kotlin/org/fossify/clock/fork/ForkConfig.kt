package org.fossify.clock.fork

import android.content.Context
import androidx.core.content.edit

/** Aubade fork settings, in their own preferences file so upstream's config is untouched. */
class ForkConfig(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var flipToSnooze: Boolean
        get() = prefs.getBoolean(KEY_FLIP, true)
        set(value) = prefs.edit { putBoolean(KEY_FLIP, value) }

    /** How the alarm screen stops the alarm: [STOP_HOLD] (fork screen) or [STOP_SWIPE] (upstream screen). */
    var stopGesture: String
        get() = prefs.getString(KEY_STOP, STOP_HOLD).takeIf { it in STOP_CHOICES } ?: STOP_HOLD
        set(value) = prefs.edit { putString(KEY_STOP, value) }

    /** Last ForkSounds.SET_VERSION added to the sound picker. */
    var soundSetVersion: Int
        get() = prefs.getInt(KEY_SOUNDS, 0)
        set(value) = prefs.edit { putInt(KEY_SOUNDS, value) }

    var holdMillis: Long
        get() = prefs.getLong(KEY_HOLD, DEFAULT_HOLD_MILLIS).takeIf { it in HOLD_CHOICES } ?: DEFAULT_HOLD_MILLIS
        set(value) = prefs.edit { putLong(KEY_HOLD, value) }

    companion object {
        /** Validated on 2026-12-08. */
        const val DEFAULT_HOLD_MILLIS = 1000L
        val HOLD_CHOICES = listOf(600L, 1000L, 1500L)
        const val STOP_HOLD = "hold"
        const val STOP_SWIPE = "swipe"
        val STOP_CHOICES = listOf(STOP_HOLD, STOP_SWIPE)
        private const val PREFS = "aubade"
        private const val KEY_FLIP = "flip_to_snooze"
        private const val KEY_HOLD = "hold_to_stop_millis"
        private const val KEY_STOP = "stop_gesture"
        private const val KEY_SOUNDS = "sound_set_version"
    }
}
