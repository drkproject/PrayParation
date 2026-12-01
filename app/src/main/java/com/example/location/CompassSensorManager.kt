package com.example.location

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class CompassState(
    val azimuthDegrees: Float = 0f,
    val isSensorAvailable: Boolean = true,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
)

@Composable
fun rememberCompassState(
    latitude: Double,
    longitude: Double,
): CompassState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(CompassState()) }

    DisposableEffect(context, latitude, longitude) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sensorManager == null) {
            state = CompassState(isSensorAvailable = false)
            return@DisposableEffect onDispose {}
        }

        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
            state = CompassState(isSensorAvailable = false)
            return@DisposableEffect onDispose {}
        }

        val declination = try {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        } catch (_: Exception) {
            0f
        }

        var smoothedSin = 0f
        var smoothedCos = 1f
        var hasInit = false
        val alpha = 0.16f

        val accelReading = FloatArray(3)
        val magnetReading = FloatArray(3)
        var hasAccel = false
        var hasMagnet = false
        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        fun updateHeading(rawAzimuthDeg: Float, accuracy: Int) {
            val trueNorth = ((rawAzimuthDeg + declination) % 360f + 360f) % 360f
            val rad = Math.toRadians(trueNorth.toDouble())
            val s = sin(rad).toFloat()
            val c = cos(rad).toFloat()
            if (!hasInit) {
                smoothedSin = s
                smoothedCos = c
                hasInit = true
            } else {
                smoothedSin += alpha * (s - smoothedSin)
                smoothedCos += alpha * (c - smoothedCos)
            }
            val filteredDeg = ((Math.toDegrees(atan2(smoothedSin.toDouble(), smoothedCos.toDouble())) + 360.0) % 360.0).toFloat()
            state = CompassState(
                azimuthDegrees = filteredDeg,
                isSensorAvailable = true,
                accuracy = accuracy,
            )
        }

        val listener = object : SensorEventListener {
            private var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                        updateHeading(deg, lastAccuracy)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelReading, 0, 3)
                        hasAccel = true
                        if (hasMagnet && SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                            updateHeading(deg, lastAccuracy)
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magnetReading, 0, 3)
                        hasMagnet = true
                        lastAccuracy = event.accuracy
                        if (hasAccel && SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                            updateHeading(deg, lastAccuracy)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    lastAccuracy = accuracy
                }
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return state
}
