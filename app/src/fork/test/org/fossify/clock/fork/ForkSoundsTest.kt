package org.fossify.clock.fork

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.commons.models.AlarmSound
import org.junit.Assert.assertEquals
import org.junit.Test

class ForkSoundsTest {
    private val sounds = listOf("Brook" to "android.resource://p/raw/a", "Bells" to "android.resource://p/raw/b")
    private val type = object : TypeToken<ArrayList<AlarmSound>>() {}.type

    @Test
    fun emptyListGetsIdsAfterCommonsMinimum() {
        val list = ForkSounds.merge(emptyList(), sounds)
        assertEquals(listOf(1001, 1002), list.map { it.id })
        assertEquals("Brook", list[0].title)
        assertEquals("android.resource://p/raw/b", list[1].uri)
    }

    @Test
    fun userSoundsAreKeptAndIdsFollowTheHighest() {
        val list = ForkSounds.merge(listOf(AlarmSound(1004, "Mine", "content://x")), sounds)
        assertEquals(listOf("Mine", "Brook", "Bells"), list.map { it.title })
        assertEquals(listOf(1004, 1005, 1006), list.map { it.id })
    }

    @Test
    fun soundAlreadyListedIsNotAddedTwice() {
        val once = ForkSounds.merge(emptyList(), sounds)
        assertEquals(2, ForkSounds.merge(once, sounds).size)
    }

    @Test
    fun entriesGsonCannotMapAreDroppedThenReadded() {
        // What rc3 and rc4 stored, as a minified build reads it: keys that match no field, so null uri and title.
        val broken: List<AlarmSound> = Gson().fromJson("""[{"zz":1001,"yy":"Brook","xx":"android.resource://p/raw/a"}]""", type)
        val list = ForkSounds.merge(broken, sounds)
        assertEquals(listOf("Brook", "Bells"), list.map { it.title })
        assertEquals(listOf(1001, 1002), list.map { it.id })
    }

    @Test
    fun roundTripThroughGsonKeepsEverything() {
        val list = ForkSounds.merge(emptyList(), sounds)
        val back: List<AlarmSound> = Gson().fromJson(Gson().toJson(list, type), type)
        assertEquals(list, back)
    }
}
