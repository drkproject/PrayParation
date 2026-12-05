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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CompassState(
    val azimuthDegrees: Float = 0f,
    val isSensorAvailable: Boolean = true,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
    val magneticFieldMicroTesla: Float = 0f,
    val autoCalibrationProgress: Float = 0f,
)

@Composable
fun rememberCompassState(
    latitude: Double,
    longitude: Double,
    calibrationSessionId: Int = 0,
    isAutoCalibrating: Boolean = false,
    onAutoCalibrationFinished: () -> Unit = {},
): CompassState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(CompassState()) }

    DisposableEffect(context, latitude, longitude, calibrationSessionId, isAutoCalibrating) {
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
        val alpha = if (isAutoCalibrating) 0.28f else 0.16f

        val accelReading = FloatArray(3)
        val magnetReading = FloatArray(3)
        var hasAccel = false
        var hasMagnet = false
        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        var currentFieldStrength = 0f

        // Track 3D figure-8 motion coverage during auto calibration
        val visitedYawBuckets = mutableSetOf<Int>()
        val visitedTiltBuckets = mutableSetOf<Int>()
        var lastYaw = 0f
        var cumulativeSweepDeg = 0f
        var completedNotified = false

        fun computeCalibrationProgress(yawDeg: Float, pitchRad: Float, rollRad: Float): Float {
            if (!isAutoCalibrating) return 0f
            val yawBucket = ((yawDeg % 360f + 360f) % 360f / 30f).toInt().coerceIn(0, 11)
            visitedYawBuckets.add(yawBucket)

            val pitchBucket = ((Math.toDegrees(pitchRad.toDouble()) + 90.0) / 30.0).toInt().coerceIn(0, 5)
            val rollBucket = ((Math.toDegrees(rollRad.toDouble()) + 180.0) / 60.0).toInt().coerceIn(0, 5)
            visitedTiltBuckets.add(pitchBucket * 10 + rollBucket)

            var delta = abs(yawDeg - lastYaw)
            if (delta > 180f) delta = 360f - delta
            if (hasInit && delta < 45f) {
                cumulativeSweepDeg += delta
            }
            lastYaw = yawDeg

            val sweepFactor = (cumulativeSweepDeg / 320f).coerceIn(0f, 1f)
            val tiltFactor = (visitedTiltBuckets.size / 4f).coerceIn(0f, 1f)
            val bucketFactor = (visitedYawBuckets.size / 6f).coerceIn(0f, 1f)
            return ((sweepFactor * 0.45f) + (tiltFactor * 0.30f) + (bucketFactor * 0.25f)).coerceIn(0f, 1f)
        }

        fun updateHeading(rawAzimuthDeg: Float, pitchRad: Float, rollRad: Float, accuracy: Int) {
            val trueNorth = ((rawAzimuthDeg + declination) % 360f + 360f) % 360f
            val rad = Math.toRadians(trueNorth.toDouble())
            val s = sin(rad).toFloat()
            val c = cos(rad).toFloat()
            if (!hasInit) {
                smoothedSin = s
                smoothedCos = c
                lastYaw = trueNorth
                hasInit = true
            } else {
                smoothedSin += alpha * (s - smoothedSin)
                smoothedCos += alpha * (c - smoothedCos)
            }
            val filteredDeg = ((Math.toDegrees(atan2(smoothedSin.toDouble(), smoothedCos.toDouble())) + 360.0) % 360.0).toFloat()
            val progress = computeCalibrationProgress(filteredDeg, pitchRad, rollRad)

            state = CompassState(
                azimuthDegrees = filteredDeg,
                isSensorAvailable = true,
                accuracy = accuracy,
                magneticFieldMicroTesla = currentFieldStrength,
                autoCalibrationProgress = progress,
            )

            if (isAutoCalibrating && progress >= 0.99f && !completedNotified) {
                completedNotified = true
                onAutoCalibrationFinished()
            }
        }

        val listener = object : SensorEventListener {
            private var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                        updateHeading(deg, orientationAngles[1], orientationAngles[2], lastAccuracy)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelReading, 0, 3)
                        hasAccel = true
                        if (rotationSensor == null && hasMagnet && SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                            updateHeading(deg, orientationAngles[1], orientationAngles[2], lastAccuracy)
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magnetReading, 0, 3)
                        hasMagnet = true
                        lastAccuracy = event.accuracy
                        currentFieldStrength = sqrt(
                            event.values[0] * event.values[0] +
                                event.values[1] * event.values[1] +
                                event.values[2] * event.values[2]
                        )
                        if (rotationSensor == null && hasAccel && SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                            updateHeading(deg, orientationAngles[1], orientationAngles[2], lastAccuracy)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    lastAccuracy = accuracy
                    state = state.copy(accuracy = accuracy)
                }
            }
        }

        val rate = if (isAutoCalibrating) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_UI
        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, rate)
            // Also listen to magnetometer if available to read live µT strength and accuracy
            magnetSensor?.let { sensorManager.registerListener(listener, it, rate) }
        } else {
            sensorManager.registerListener(listener, accelSensor, rate)
            sensorManager.registerListener(listener, magnetSensor, rate)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return state
}
