package com.astrava.explorer.core.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class CompassAccuracy { HIGH, MEDIUM, LOW, UNAVAILABLE }

data class SkyOrientation(
    val azimuthDeg: Double, // True North corrected heading [0, 360)
    val altitudeDeg: Double, // Camera look elevation [-90, +90]
    val accuracy: CompassAccuracy,
    val sensorAvailable: Boolean,
    val usingFallbackSensors: Boolean = false,
)

/**
 * Battery-conscious sensor fusion tracker for AR Sky Explorer.
 * Prefers TYPE_ROTATION_VECTOR, falls back cleanly to Accelerometer + Magnetometer,
 * applies GeomagneticField true-north declination correction, and applies low-pass smoothing.
 */
@Singleton
class SkyOrientationTracker @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun observeOrientation(latDeg: Double, lonDeg: Double): Flow<SkyOrientation> = callbackFlow {
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            trySend(
                SkyOrientation(
                    azimuthDeg = 180.0,
                    altitudeDeg = 35.0,
                    accuracy = CompassAccuracy.UNAVAILABLE,
                    sensorAvailable = false,
                )
            )
            awaitClose { }
            return@callbackFlow
        }

        val declination = try {
            GeomagneticField(
                latDeg.toFloat(),
                lonDeg.toFloat(),
                0f,
                System.currentTimeMillis(),
            ).declination.toDouble()
        } catch (_: Exception) {
            0.0
        }

        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val accelValues = FloatArray(3)
        val magValues = FloatArray(3)
        var hasAccel = false
        var hasMag = false
        var smoothedAz = 180.0
        var smoothedAlt = 35.0
        var initialized = false
        var currentAccuracy = CompassAccuracy.MEDIUM

        fun emitFromMatrix(matrix: FloatArray, usingFallback: Boolean) {
            // Remap so the phone's rear camera axis (+Z out of back, -Z into screen) drives sky look angle
            SensorManager.remapCoordinateSystem(
                matrix,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Z,
                remappedMatrix,
            )
            val orientation = FloatArray(3)
            SensorManager.getOrientation(remappedMatrix, orientation)

            val rawAzDeg = (Math.toDegrees(orientation[0].toDouble()) + declination + 360.0) % 360.0
            val rawAltDeg = (-Math.toDegrees(orientation[1].toDouble())).coerceIn(-90.0, 90.0)

            val alpha = 0.16
            if (!initialized) {
                smoothedAz = rawAzDeg
                smoothedAlt = rawAltDeg
                initialized = true
            } else {
                var deltaAz = rawAzDeg - smoothedAz
                if (deltaAz > 180.0) deltaAz -= 360.0
                if (deltaAz < -180.0) deltaAz += 360.0
                smoothedAz = (smoothedAz + alpha * deltaAz + 360.0) % 360.0
                smoothedAlt += alpha * (rawAltDeg - smoothedAlt)
            }

            trySend(
                SkyOrientation(
                    azimuthDeg = (smoothedAz * 10.0).roundToInt() / 10.0,
                    altitudeDeg = (smoothedAlt * 10.0).roundToInt() / 10.0,
                    accuracy = currentAccuracy,
                    sensorAvailable = true,
                    usingFallbackSensors = usingFallback,
                )
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        emitFromMatrix(rotationMatrix, usingFallback = false)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelValues, 0, 3)
                        hasAccel = true
                        if (hasMag && SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)) {
                            emitFromMatrix(rotationMatrix, usingFallback = true)
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magValues, 0, 3)
                        hasMag = true
                        // Sanity check magnetic field intensity for calibration feedback (Earth ~ 25–65 uT)
                        val norm = hypot(hypot(magValues[0].toDouble(), magValues[1].toDouble()), magValues[2].toDouble())
                        if (norm < 18.0 || norm > 80.0) {
                            currentAccuracy = CompassAccuracy.LOW
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    currentAccuracy = when (accuracy) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
                        SensorManager.SENSOR_STATUS_ACCURACY_LOW,
                        SensorManager.SENSOR_STATUS_UNRELIABLE -> CompassAccuracy.LOW
                        else -> CompassAccuracy.UNAVAILABLE
                    }
                }
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
            magSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    fun hasRotationSensor(): Boolean = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null
    fun hasMagnetometer(): Boolean = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
}
