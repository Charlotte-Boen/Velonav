package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import com.example.model.CompassAccuracy
import com.example.model.CompassData
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

class CompassSensorManager(context: Context) {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun observeCompass(): Flow<CompassData> = callbackFlow {
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val useRotationVector = rotationSensor != null
        val useAccelMag = !useRotationVector && accelerometer != null && magnetometer != null

        if (!useRotationVector && !useAccelMag) {
            trySend(
                CompassData(
                    azimuthDegrees = 0f,
                    accuracy = CompassAccuracy.UNAVAILABLE,
                    isSensorAvailable = false
                )
            )
            awaitClose { }
            return@callbackFlow
        }

        // Run high-frequency 120Hz sensor fusion on a dedicated background HandlerThread
        // so SensorEvent callbacks never block the UI/RenderThread 8.33ms frame budget.
        val sensorThread = HandlerThread("CompassSensor120Hz").apply { start() }
        val sensorHandler = Handler(sensorThread.looper)

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false

        var smoothedSin = 0.0
        var smoothedCos = 1.0
        var smoothedPitch = 0f
        var smoothedRoll = 0f
        var initialized = false
        var lastSampleTimeNs = 0L
        var lastEmitTimeNs = 0L
        var lastEmittedAzimuth = Float.NaN
        var lastEmittedPitch = Float.NaN
        var lastEmittedRoll = Float.NaN
        var lastEmittedAccuracy = CompassAccuracy.HIGH
        var currentAccuracy = CompassAccuracy.HIGH

        fun emitOrientation(azimuthRad: Float, pitchRad: Float, rollRad: Float) {
            val nowNs = SystemClock.elapsedRealtimeNanos()
            val dtSec = if (lastSampleTimeNs == 0L) {
                0.008333 // ~120Hz default step
            } else {
                ((nowNs - lastSampleTimeNs) / 1_000_000_000.0).coerceIn(0.002, 0.25)
            }
            lastSampleTimeNs = nowNs

            // Time-constant exponential filter (frame-rate independent at 60/90/120Hz)
            val azimuthAlpha = 1.0 - exp(-dtSec / AZIMUTH_TIME_CONSTANT_SEC)
            val tiltAlpha = (1.0 - exp(-dtSec / TILT_TIME_CONSTANT_SEC)).toFloat()

            val sinVal = sin(azimuthRad.toDouble())
            val cosVal = cos(azimuthRad.toDouble())
            val rawPitchDeg = Math.toDegrees(pitchRad.toDouble()).toFloat()
            val rawRollDeg = Math.toDegrees(rollRad.toDouble()).toFloat()

            if (!initialized) {
                smoothedSin = sinVal
                smoothedCos = cosVal
                smoothedPitch = rawPitchDeg
                smoothedRoll = rawRollDeg
                initialized = true
            } else {
                smoothedSin = smoothedSin * (1.0 - azimuthAlpha) + sinVal * azimuthAlpha
                smoothedCos = smoothedCos * (1.0 - azimuthAlpha) + cosVal * azimuthAlpha
                smoothedPitch = smoothedPitch * (1f - tiltAlpha) + rawPitchDeg * tiltAlpha
                smoothedRoll = smoothedRoll * (1f - tiltAlpha) + rawRollDeg * tiltAlpha
            }

            // Pace emissions to ~120Hz (~8.0ms) so UI gets full 120fps motion without bursty wakeups
            if (lastEmitTimeNs != 0L && nowNs - lastEmitTimeNs < MIN_EMIT_INTERVAL_NS) {
                return
            }

            val smoothedRad = atan2(smoothedSin, smoothedCos)
            val degrees = ((Math.toDegrees(smoothedRad).toFloat() % 360f) + 360f) % 360f

            val deltaAzimuth = if (lastEmittedAzimuth.isNaN()) 999f else {
                val rawDiff = abs(degrees - lastEmittedAzimuth)
                min(rawDiff, 360f - rawDiff)
            }
            val deltaPitch = if (lastEmittedPitch.isNaN()) 999f else abs(smoothedPitch - lastEmittedPitch)
            val deltaRoll = if (lastEmittedRoll.isNaN()) 999f else abs(smoothedRoll - lastEmittedRoll)
            if (deltaAzimuth < 0.05f &&
                deltaPitch < 0.04f &&
                deltaRoll < 0.04f &&
                currentAccuracy == lastEmittedAccuracy
            ) {
                return
            }

            lastEmitTimeNs = nowNs
            lastEmittedAzimuth = degrees
            lastEmittedPitch = smoothedPitch
            lastEmittedRoll = smoothedRoll
            lastEmittedAccuracy = currentAccuracy

            trySend(
                CompassData(
                    azimuthDegrees = degrees,
                    accuracy = currentAccuracy,
                    isSensorAvailable = true,
                    pitchDegrees = smoothedPitch,
                    rollDegrees = smoothedRoll
                )
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        emitOrientation(
                            azimuthRad = orientationAngles[0],
                            pitchRad = orientationAngles[1],
                            rollRad = orientationAngles[2]
                        )
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        val alpha = 0.22f
                        for (i in 0..2) {
                            gravity[i] = if (hasGravity) {
                                gravity[i] * (1f - alpha) + event.values[i] * alpha
                            } else {
                                event.values[i]
                            }
                        }
                        hasGravity = true
                        if (hasGeomagnetic &&
                            SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                        ) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            emitOrientation(
                                azimuthRad = orientationAngles[0],
                                pitchRad = orientationAngles[1],
                                rollRad = orientationAngles[2]
                            )
                        }
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        val alpha = 0.22f
                        for (i in 0..2) {
                            geomagnetic[i] = if (hasGeomagnetic) {
                                geomagnetic[i] * (1f - alpha) + event.values[i] * alpha
                            } else {
                                event.values[i]
                            }
                        }
                        hasGeomagnetic = true
                        if (hasGravity &&
                            SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                        ) {
                            SensorManager.getOrientation(rotationMatrix, orientationAngles)
                            emitOrientation(
                                azimuthRad = orientationAngles[0],
                                pitchRad = orientationAngles[1],
                                rollRad = orientationAngles[2]
                            )
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_ROTATION_VECTOR ||
                    sensor?.type == Sensor.TYPE_MAGNETIC_FIELD
                ) {
                    currentAccuracy = when (accuracy) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
                        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.LOW
                        else -> CompassAccuracy.UNRELIABLE
                    }
                }
            }
        }

        // Request 120Hz (8,333 us) sampling; Android automatically clamps to sensor's minDelay
        // without requiring HIGH_SAMPLING_RATE_SENSORS permission (since <= 200Hz).
        if (useRotationVector) {
            val samplingUs = maxOf(TARGET_120HZ_PERIOD_US, rotationSensor!!.minDelay)
            sensorManager.registerListener(listener, rotationSensor, samplingUs, sensorHandler)
        } else {
            val accelUs = maxOf(TARGET_120HZ_PERIOD_US, accelerometer!!.minDelay)
            val magUs = maxOf(TARGET_120HZ_PERIOD_US, magnetometer!!.minDelay)
            sensorManager.registerListener(listener, accelerometer, accelUs, sensorHandler)
            sensorManager.registerListener(listener, magnetometer, magUs, sensorHandler)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
            sensorThread.quitSafely()
        }
    }.conflate()

    companion object {
        // 8,333 us = 120Hz (well under Android 12+ 200Hz HIGH_SAMPLING_RATE_SENSORS cap)
        private const val TARGET_120HZ_PERIOD_US = 8_333
        private const val MIN_EMIT_INTERVAL_NS = 8_000_000L
        private const val AZIMUTH_TIME_CONSTANT_SEC = 0.085
        private const val TILT_TIME_CONSTANT_SEC = 0.065
    }
}
