package org.fossify.clock.fork

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Looper
import android.os.SystemClock
import android.view.View
import androidx.core.view.drawToBitmap
import androidx.core.widget.NestedScrollView
import org.fossify.clock.R
import org.fossify.clock.activities.AlarmActivity
import org.fossify.clock.activities.MainActivity
import org.fossify.clock.activities.SettingsActivity
import org.fossify.clock.extensions.config
import org.fossify.clock.extensions.dbHelper
import org.fossify.clock.extensions.timerHelper
import org.fossify.clock.helpers.ALARM_ID
import org.fossify.clock.helpers.OPEN_TAB
import org.fossify.clock.helpers.TAB_ALARM
import org.fossify.clock.helpers.TAB_CLOCK
import org.fossify.clock.helpers.TAB_TIMER
import org.fossify.clock.models.Alarm
import org.fossify.clock.models.Timer
import org.fossify.clock.models.TimerState
import org.fossify.commons.helpers.FRIDAY_BIT
import org.fossify.commons.helpers.MONDAY_BIT
import org.fossify.commons.helpers.SATURDAY_BIT
import org.fossify.commons.helpers.SUNDAY_BIT
import org.fossify.commons.helpers.THURSDAY_BIT
import org.fossify.commons.helpers.TUESDAY_BIT
import org.fossify.commons.helpers.WEDNESDAY_BIT
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.SimpleTimeZone
import java.util.TimeZone

/**
 * Renders the store listing screenshots, with invented alarms, into fastlane/metadata. Only on request:
 * ./gradlew testFossDebugUnitTest -Pscreenshots --tests '*StoreScreenshots*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class StoreScreenshots(private val locale: String, private val labels: Labels) {
    class Labels(val work: String, val run: String, val weekend: String, val tea: String, val pasta: String)

    private val app get() = RuntimeEnvironment.getApplication()
    private var workAlarmId = 0

    @Before
    fun seed() {
        assumeTrue(System.getProperty("screenshots") == "on")
        val weekdays = MONDAY_BIT or TUESDAY_BIT or WEDNESDAY_BIT or THURSDAY_BIT or FRIDAY_BIT
        app.dbHelper.deleteAlarms(app.dbHelper.getAlarms())
        workAlarmId = alarm(7 * 60, weekdays, true, labels.work, R.raw.fork_sound_dawn_chorus)
        alarm(6 * 60 + 15, TUESDAY_BIT or THURSDAY_BIT, false, labels.run, R.raw.fork_sound_marimba)
        alarm(9 * 60 + 30, SATURDAY_BIT or SUNDAY_BIT, true, labels.weekend, R.raw.fork_sound_brook)
        app.config.selectedTimeZones = setOf("14", "90", "75") // New York, London, Tokyo
        // TextClock reads Robolectric's clock, which starts in 1970.
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis())
        app.timerHelper.getTimers { app.timerHelper.deleteTimers(it) }
        settle()
        timer(4 * 60, labels.tea, TimerState.Idle)
        settle()
        timer(11 * 60, labels.pasta, TimerState.Paused(11 * 60_000L, 7 * 60_000L + 24_000L))
        settle()
    }

    private fun alarm(minutes: Int, days: Int, enabled: Boolean, label: String, sound: Int): Int =
        app.dbHelper.insertAlarm(
            Alarm(0, minutes, days, enabled, true, "", ForkSounds.uriOf(app, sound), label),
        )

    private fun timer(seconds: Int, label: String, state: TimerState) = app.timerHelper.insertOrUpdateTimer(
        Timer(null, seconds, state, false, "", "", label, System.currentTimeMillis()),
    )

    /** Lets the background threads of Commons and the main looper finish. */
    private fun settle() = repeat(10) {
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun <T : Activity> save(
        rank: Int,
        type: Class<T>,
        intent: Intent = Intent(),
        prepare: (T) -> Unit = {},
    ) {
        val activity = Robolectric.buildActivity(type, intent.setClass(app, type)).setup().get()
        settle()
        prepare(activity)
        settle()
        // Gradle runs the tests from app/.
        val folder = File("../fastlane/metadata/android/$locale/images/phoneScreenshots").apply { mkdirs() }
        val bitmap = activity.window.decorView.drawToBitmap()
        File(folder, "$rank.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** A made-up time zone, in which it is now 7:00. */
    @Test fun ringing() {
        val realZone = TimeZone.getDefault()
        val sinceMidnightUtc = System.currentTimeMillis() % DAY_MILLIS
        TimeZone.setDefault(SimpleTimeZone((7 * HOUR_MILLIS - sinceMidnightUtc).toInt(), "7:00"))
        try {
            save(1, AlarmActivity::class.java, Intent().putExtra(ALARM_ID, workAlarmId))
        } finally {
            TimeZone.setDefault(realZone)
        }
    }

    @Test fun alarms() = save(2, MainActivity::class.java, Intent().putExtra(OPEN_TAB, TAB_ALARM))

    @Test fun clock() = save(3, MainActivity::class.java, Intent().putExtra(OPEN_TAB, TAB_CLOCK))

    @Test fun timers() = save(4, MainActivity::class.java, Intent().putExtra(OPEN_TAB, TAB_TIMER))

    /** Scrolled down to the alarm settings, where the rows of the fork are. */
    @Test fun settings() = save(5, SettingsActivity::class.java) { activity ->
        val row = ArrayList<View>()
        activity.window.decorView.findViewsWithText(row, app.getString(R.string.fork_settings_stop), View.FIND_VIEWS_WITH_TEXT)
        val scroll = generateSequence(row.first().parent) { it.parent }.filterIsInstance<NestedScrollView>().first()
        val bounds = Rect().also { row.first().getDrawingRect(it) }
        scroll.offsetDescendantRectToMyCoords(row.first(), bounds)
        scroll.scrollTo(0, bounds.top - scroll.height / 2)
    }

    private companion object {
        const val HOUR_MILLIS = 3_600_000L
        const val DAY_MILLIS = 24 * HOUR_MILLIS
    }
}

@Config(sdk = [36], qualifiers = "en-rUS-w400dp-h860dp-night-xxhdpi")
class StoreScreenshotsEnglishTest :
    StoreScreenshots("en-US", Labels("Work", "Morning run", "Weekend", "Tea", "Pasta"))

@Config(sdk = [36], qualifiers = "fr-rFR-w400dp-h860dp-night-xxhdpi")
class StoreScreenshotsFrenchTest :
    StoreScreenshots("fr-FR", Labels("Travail", "Course à pied", "Week-end", "Thé", "Pâtes"))
