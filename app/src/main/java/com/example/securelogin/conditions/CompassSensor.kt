package com.example.securelogin.conditions

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Condition 3 – the device points north.
 * Fuses TYPE_ACCELEROMETER and TYPE_MAGNETIC_FIELD with getRotationMatrix + getOrientation.
 * Call [start] in onResume and [stop] in onPause.
 */
class CompassSensor(
    context: Context,
    private val onAzimuth: (Float) -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private val rotation = FloatArray(9)
    private val orientation = FloatArray(3)
    private var running = false

    val isAvailable: Boolean get() = accelerometer != null && magnetometer != null

    fun start() {
        if (running || !isAvailable) return
        sensorManager!!.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI)
        running = true
    }

    fun stop() {
        if (!running) return
        sensorManager?.unregisterListener(this)
        running = false
        hasGravity = false
        hasGeomagnetic = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                lowPass(event.values, gravity, hasGravity); hasGravity = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                lowPass(event.values, geomagnetic, hasGeomagnetic); hasGeomagnetic = true
            }
            else -> return
        }
        if (!hasGravity || !hasGeomagnetic) return
        if (SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)) {
            SensorManager.getOrientation(rotation, orientation)
            onAzimuth(normalize(Math.toDegrees(orientation[0].toDouble()).toFloat()))
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun lowPass(input: FloatArray, output: FloatArray, initialized: Boolean) {
        for (i in 0 until 3) {
            output[i] = if (initialized) output[i] + ALPHA * (input[i] - output[i]) else input[i]
        }
    }

    companion object {
        private const val ALPHA = 0.25f
        const val TOLERANCE_DEG = 20f

        fun normalize(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f

        /** True when azimuth is within ±20° of north: [340, 360) or [0, 20]. */
        fun isNorth(azimuth: Float): Boolean {
            val a = normalize(azimuth)
            return a >= 360f - TOLERANCE_DEG || a <= TOLERANCE_DEG
        }
    }
}
