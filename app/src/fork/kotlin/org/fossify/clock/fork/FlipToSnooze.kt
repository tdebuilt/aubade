package org.fossify.clock.fork

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Aubade fork: while an alarm rings, turning the phone face down for one second snoozes it, then
 * the phone vibrates twice since the screen cannot be seen. Owned by AlarmService.
 */
class FlipToSnooze(private val context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val handler = Handler(Looper.getMainLooper())
    private var detector: FlipDetector? = null
    private var onFlip: (() -> Unit)? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /** Starts listening; does nothing if the setting is off or the phone has no usable sensor. */
    fun start(maxRingMillis: Long, onFlip: () -> Unit) {
        stop()
        if (!ForkConfig(context).flipToSnooze) return
        val gravity = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val sensor = gravity ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        // Raw accelerometer readings include shakes: smooth them.
        detector = FlipDetector(smoothing = if (gravity != null) 0f else ACCEL_SMOOTHING)
        this.onFlip = onFlip
        // The screen may turn off face down: keep the CPU awake so readings keep coming.
        wakeLock = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Aubade:flip")
            .apply { acquire(maxRingMillis + WAKE_LOCK_MARGIN_MILLIS) }
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        detector = null
        onFlip = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val current = detector ?: return
        if (current.onReading(event.values[2], SystemClock.uptimeMillis())) {
            val callback = onFlip
            stop()
            callback?.invoke()
            // After the service has stopped the ringing vibration, which it cancels on stop.
            val appContext = context.applicationContext
            handler.postDelayed({ vibrateTwice(appContext) }, CONFIRM_DELAY_MILLIS)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun vibrateTwice(context: Context) {
        @Suppress("DEPRECATION")
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        vibrator.vibrate(VibrationEffect.createWaveform(CONFIRM_PATTERN, -1))
    }

    private companion object {
        const val ACCEL_SMOOTHING = 0.8f
        const val WAKE_LOCK_MARGIN_MILLIS = 10_000L
        const val CONFIRM_DELAY_MILLIS = 600L
        val CONFIRM_PATTERN = longArrayOf(0, 120, 150, 120)
    }
}
