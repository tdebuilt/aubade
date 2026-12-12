package org.fossify.clock.fork

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.SystemClock
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.min

/**
 * Aubade fork: large round Stop button. A ring fills while the finger stays down; the alarm stops
 * once it is full. Driven by its own clock, so a system animation scale of 0 cannot skip the hold.
 */
class HoldToStopView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var onCompleted: (() -> Unit)? = null
    var label: String = ""
        set(value) { field = value; invalidate() }
    var hint: String = ""
        set(value) { field = value; invalidate() }

    private var gesture = HoldGesture(DEFAULT_HOLD_MILLIS)
    private var shownProgress = 0f

    private val density = resources.displayMetrics.density
    private val ringWidth = RING_WIDTH_DP * density
    private val ringGap = RING_GAP_DP * density
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ringWidth
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ringWidth
        strokeCap = Paint.Cap.ROUND
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        textSize = LABEL_SP * resources.displayMetrics.scaledDensity
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = HINT_SP * resources.displayMetrics.scaledDensity
    }
    private val arcBounds = RectF()

    private val frame = object : Runnable {
        override fun run() {
            val now = SystemClock.uptimeMillis()
            if (gesture.tick(now)) {
                shownProgress = 1f
                invalidate()
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onCompleted?.invoke()
                return
            }
            if (gesture.isPressed) {
                shownProgress = gesture.progress(now)
                invalidate()
                postOnAnimation(this)
            }
        }
    }

    fun setHoldMillis(millis: Long) {
        gesture = HoldGesture(millis)
        shownProgress = 0f
        invalidate()
    }

    fun setColors(fill: Int, onFill: Int, ring: Int, track: Int) {
        fillPaint.color = fill
        labelPaint.color = onFill
        hintPaint.color = onFill
        progressPaint.color = ring
        trackPaint.color = track
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled || gesture.isCompleted) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                gesture.press(SystemClock.uptimeMillis())
                isPressed = true
                postOnAnimation(frame)
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isPressed = false
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
                if (!gesture.isCompleted) {
                    gesture.release()
                    removeCallbacks(frame)
                    shownProgress = 0f
                    invalidate()
                }
            }
        }
        return true
    }

    /** A plain tap does nothing: only a full hold stops the alarm. */
    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    /** Screen readers cannot hold: their activation completes the gesture. */
    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (action == AccessibilityNodeInfo.ACTION_CLICK) {
            if (gesture.complete()) {
                shownProgress = 1f
                invalidate()
                onCompleted?.invoke()
            }
            return true
        }
        return super.performAccessibilityAction(action, arguments)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = android.widget.Button::class.java.name
        info.isClickable = true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frame)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val outer = min(width, height) / 2f - ringWidth / 2f
        val inner = outer - ringWidth / 2f - ringGap
        canvas.drawCircle(cx, cy, inner, fillPaint)
        canvas.drawCircle(cx, cy, outer, trackPaint)
        if (shownProgress > 0f) {
            arcBounds.set(cx - outer, cy - outer, cx + outer, cy + outer)
            canvas.drawArc(arcBounds, START_ANGLE, FULL_CIRCLE * shownProgress, false, progressPaint)
        }
        val labelY = cy - (labelPaint.descent() + labelPaint.ascent()) / 2f - hintPaint.textSize * 0.4f
        canvas.drawText(label, cx, labelY, labelPaint)
        if (hint.isNotEmpty()) {
            canvas.drawText(hint, cx, labelY + hintPaint.textSize * 1.5f, hintPaint)
        }
    }

    private companion object {
        const val DEFAULT_HOLD_MILLIS = 1000L
        const val RING_WIDTH_DP = 8f
        const val RING_GAP_DP = 6f
        const val LABEL_SP = 24f
        const val HINT_SP = 14f
        const val START_ANGLE = -90f
        const val FULL_CIRCLE = 360f
    }
}
