package io.hildebrandt.slopscanner.ui.capture

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import io.hildebrandt.slopscanner.capture.quartersToUpright
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** The sensor usually answers within a few hundredths of a second. */
private const val MAX_WAIT_MILLIS = 300L

/** Tells how the device is held. The screen does not, because the app is always upright. */
class TiltSensor(context: Context) {
    private val sensors = context.getSystemService(SensorManager::class.java)

    /** How many times a photo has to be turned to the right by 90 degrees. None if the device cannot tell. */
    suspend fun quartersToUpright(): Int {
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return 0
        val (right, top, out) = withTimeoutOrNull(MAX_WAIT_MILLIS) { sensors.readOnce(sensor) } ?: return 0
        return quartersToUpright(right.toDouble(), top.toDouble(), out.toDouble())
    }
}

private suspend fun SensorManager.readOnce(sensor: Sensor): FloatArray = suspendCancellableCoroutine { continuation ->
    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            unregisterListener(this)
            if (continuation.isActive) continuation.resume(event.values.copyOf())
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }
    continuation.invokeOnCancellation { unregisterListener(listener) }
    registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
}
