package org.fossify.clock.fork

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import org.fossify.clock.R
import org.fossify.clock.databinding.ActivityAlarmBinding
import org.fossify.clock.databinding.ForkActivityAlarmBinding
import org.fossify.clock.extensions.config
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.beInvisible
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.updateTextColors

/**
 * Aubade fork: the "hold" alarm screen. Stop is a press-and-hold disc, Snooze a plain button that
 * shows its duration when the app always uses the same one. With the "swipe" setting, upstream's
 * screen is left as is.
 */
object ForkAlarmScreen {
    private const val SNOOZE_BG_ALPHA = 0.14f
    private const val TRACK_ALPHA = 0.25f
    private const val SNOOZE_RADIUS_DP = 20f

    /**
     * Called first by upstream's setupAlarmButtons, after the label and time are set, and again on
     * each configuration change, which re-inflates the portrait or landscape layout. Returns false
     * when upstream's swipe screen should run instead.
     */
    fun show(
        activity: Activity,
        upstream: ActivityAlarmBinding,
        onStop: () -> Unit,
        onSnooze: () -> Unit,
    ): Boolean {
        val forkConfig = ForkConfig(activity)
        if (forkConfig.stopGesture != ForkConfig.STOP_HOLD) return false

        val binding = ForkActivityAlarmBinding.inflate(activity.layoutInflater)
        binding.reminderTitle.text = upstream.reminderTitle.text
        binding.reminderText.text = upstream.reminderText.text
        activity.setContentView(binding.root)
        activity.updateTextColors(binding.root)
        bind(
            binding = binding,
            primaryColor = activity.getProperPrimaryColor(),
            textColor = activity.getProperTextColor(),
            snoozeMinutes = activity.config.let { if (it.useSameSnooze) it.snoozeTime else null },
            holdMillis = forkConfig.holdMillis,
            showFlipHint = forkConfig.flipToSnooze,
            onStop = onStop,
            onSnooze = onSnooze,
        )
        return true
    }

    @Suppress("LongParameterList")
    private fun bind(
        binding: ForkActivityAlarmBinding,
        primaryColor: Int,
        textColor: Int,
        snoozeMinutes: Int?,
        holdMillis: Long,
        showFlipHint: Boolean,
        onStop: () -> Unit,
        onSnooze: () -> Unit,
    ) {
        val res = binding.root.resources
        binding.forkHoldStop.apply {
            label = res.getString(R.string.fork_stop)
            hint = res.getString(R.string.fork_hold)
            contentDescription = res.getString(R.string.fork_hold_a11y)
            setHoldMillis(holdMillis)
            setColors(
                fill = primaryColor,
                onFill = primaryColor.getContrastColor(),
                ring = textColor,
                track = textColor.adjustAlpha(TRACK_ALPHA),
            )
            onCompleted = onStop
        }

        binding.forkSnooze.apply {
            text = if (snoozeMinutes != null) {
                res.getString(R.string.fork_snooze_minutes, snoozeMinutes)
            } else {
                res.getString(R.string.fork_snooze)
            }
            setTextColor(textColor)
            background = GradientDrawable().apply {
                cornerRadius = SNOOZE_RADIUS_DP * res.displayMetrics.density
                setColor(textColor.adjustAlpha(SNOOZE_BG_ALPHA))
            }
            setOnClickListener { onSnooze() }
        }

        binding.forkFlipHint.apply {
            setTextColor(textColor.adjustAlpha(0.7f))
            if (showFlipHint) beVisible() else beInvisible()
        }
    }
}
