package org.fossify.clock.fork

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import org.fossify.clock.R
import org.fossify.clock.databinding.ForkSettingsRowsBinding
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.models.RadioItem

/**
 * Aubade fork: adds the fork settings under upstream's snooze time row, from code, so that
 * upstream's settings layout stays untouched. Safe to call on every onResume.
 */
object ForkSettings {
    private const val TAG = "aubade_settings"

    fun attach(activity: Activity, after: View) {
        val parent = after.parent as ViewGroup
        val rows = parent.findViewWithTag<View>(TAG)?.let { ForkSettingsRowsBinding.bind(it) }
            ?: ForkSettingsRowsBinding.inflate(activity.layoutInflater, parent, false).also {
                it.root.tag = TAG
                parent.addView(it.root, parent.indexOfChild(after) + 1)
            }
        val config = ForkConfig(activity)

        rows.forkSettingsStop.text = stopLabel(activity, config.stopGesture)
        rows.forkSettingsHoldHolder.isVisible = config.stopGesture == ForkConfig.STOP_HOLD
        rows.forkSettingsStopHolder.setOnClickListener {
            val items = ArrayList(ForkConfig.STOP_CHOICES.mapIndexed { i, gesture ->
                RadioItem(i, stopLabel(activity, gesture), gesture)
            })
            RadioGroupDialog(
                activity = activity,
                items = items,
                checkedItemId = ForkConfig.STOP_CHOICES.indexOf(config.stopGesture),
                titleId = R.string.fork_settings_stop,
            ) { value ->
                config.stopGesture = value as String
                rows.forkSettingsStop.text = stopLabel(activity, config.stopGesture)
                rows.forkSettingsHoldHolder.isVisible = config.stopGesture == ForkConfig.STOP_HOLD
            }
        }

        rows.forkSettingsFlip.isChecked = config.flipToSnooze
        rows.forkSettingsFlipHolder.setOnClickListener {
            rows.forkSettingsFlip.toggle()
            config.flipToSnooze = rows.forkSettingsFlip.isChecked
        }

        rows.forkSettingsHold.text = holdLabel(activity, config.holdMillis)
        rows.forkSettingsHoldHolder.setOnClickListener {
            val items = ArrayList(ForkConfig.HOLD_CHOICES.mapIndexed { i, ms ->
                RadioItem(i, holdLabel(activity, ms), ms)
            })
            RadioGroupDialog(
                activity = activity,
                items = items,
                checkedItemId = ForkConfig.HOLD_CHOICES.indexOf(config.holdMillis),
                titleId = R.string.fork_settings_hold,
            ) { value ->
                config.holdMillis = value as Long
                rows.forkSettingsHold.text = holdLabel(activity, config.holdMillis)
            }
        }
    }

    private fun stopLabel(activity: Activity, gesture: String): String = activity.getString(
        if (gesture == ForkConfig.STOP_SWIPE) R.string.fork_settings_stop_swipe else R.string.fork_settings_stop_hold
    )

    private fun holdLabel(activity: Activity, millis: Long): String =
        activity.getString(R.string.fork_settings_seconds, millis / 1000f)
}
