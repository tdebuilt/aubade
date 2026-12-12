package org.fossify.clock.fork

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.clock.R
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.helpers.YOUR_ALARM_SOUNDS_MIN_ID
import org.fossify.commons.models.AlarmSound

/**
 * Aubade fork: ringtones shipped with the app (res/raw, sources in fork/sounds/). They are added
 * once to Commons' "your sounds" list, which the sound picker shows and lets the user remove with a
 * long press. A removed sound is not added back: only a new [SET_VERSION] adds the sounds again.
 *
 * The list is read and written with Gson and Commons' AlarmSound, exactly as Commons does: in a
 * release build R8 renames AlarmSound's fields, so hand-written JSON keys would not match (1.1.0-rc3
 * and rc4 wrote "id", "title", "uri", read back as nulls, and the sound picker crashed).
 */
object ForkSounds {
    /** Bump when the shipped set changes. 2: repairs the entries written by rc3 and rc4. */
    const val SET_VERSION = 2

    val SOUNDS = listOf(
        R.raw.fork_sound_dawn_chorus to R.string.fork_sound_dawn_chorus,
        R.raw.fork_sound_brook to R.string.fork_sound_brook,
        R.raw.fork_sound_waves to R.string.fork_sound_waves,
        R.raw.fork_sound_rain_crickets to R.string.fork_sound_rain_crickets,
        R.raw.fork_sound_music_box to R.string.fork_sound_music_box,
        R.raw.fork_sound_marimba to R.string.fork_sound_marimba,
        R.raw.fork_sound_bells to R.string.fork_sound_bells,
    )

    private val listType = object : TypeToken<ArrayList<AlarmSound>>() {}.type

    /** Called from App.onCreate. Cheap when there is nothing to do. */
    fun register(context: Context) {
        val forkConfig = ForkConfig(context)
        if (forkConfig.soundSetVersion >= SET_VERSION) return

        val config = context.baseConfig
        val gson = Gson()
        val current: List<AlarmSound> = runCatching {
            gson.fromJson<ArrayList<AlarmSound>>(config.yourAlarmSounds, listType)
        }.getOrNull() ?: emptyList()
        val sounds = SOUNDS.map { (raw, title) -> context.getString(title) to uriOf(context, raw) }
        config.yourAlarmSounds = gson.toJson(merge(current, sounds), listType)
        forkConfig.soundSetVersion = SET_VERSION
    }

    /** `android.resource://<package>/raw/<name>`: stable across builds, unlike a resource id. */
    fun uriOf(context: Context, raw: Int): String =
        "android.resource://${context.packageName}/raw/${context.resources.getResourceEntryName(raw)}"

    /**
     * Drops unreadable entries (null uri or title, as rc3 and rc4 left them), then appends [sounds]
     * (title to uri) whose uri is not listed yet. New ids follow the highest one, as Commons does.
     */
    fun merge(current: List<AlarmSound>, sounds: List<Pair<String, String>>): List<AlarmSound> {
        // Gson bypasses Kotlin nullability: a field missing from the JSON is null at runtime.
        @Suppress("SENSELESS_COMPARISON", "UNNECESSARY_SAFE_CALL")
        val kept = current.filter { it.uri?.isNotEmpty() == true && it.title != null }.toMutableList()
        val uris = kept.map { it.uri }.toMutableSet()
        var nextId = maxOf(YOUR_ALARM_SOUNDS_MIN_ID, kept.maxOfOrNull { it.id } ?: 0) + 1
        for ((title, uri) in sounds) {
            if (!uris.add(uri)) continue
            kept.add(AlarmSound(nextId++, title, uri))
        }
        return kept
    }
}
