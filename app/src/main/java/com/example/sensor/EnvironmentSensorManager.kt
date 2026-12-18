package com.example.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

data class BarometerReading(
    val isSupported: Boolean = false,
    val pressureHpa: Float? = null
)

data class ThermometerReading(
    val isSupported: Boolean = false,
    val ambientTempCelsius: Float? = null
)

data class DecibelReading(
    val isHardwareSupported: Boolean = false,
    val decibelDb: Float? = null
)

class EnvironmentSensorManager(context: Context) {
    private val appContext = context.applicationContext
    private val sensorManager =
        appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun isMicrophoneFeaturePresent(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)

    fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun observeBarometer(): Flow<BarometerReading> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
        if (sensor == null) {
            trySend(BarometerReading(isSupported = false, pressureHpa = null))
            awaitClose { }
            return@callbackFlow
        }

        trySend(BarometerReading(isSupported = true, pressureHpa = null))
        var lastEmitMs = 0L
        var lastValue = Float.NaN

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_PRESSURE && event.values.isNotEmpty()) {
                    val value = event.values[0]
                    if (value.isNaN() || value <= 0f) return
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastEmitMs < 250L && !lastValue.isNaN() && abs(value - lastValue) < 0.1f) {
                        return
                    }
                    lastEmitMs = now
                    lastValue = value
                    trySend(BarometerReading(isSupported = true, pressureHpa = value))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    fun observeThermometer(): Flow<ThermometerReading> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)
        if (sensor == null) {
            trySend(ThermometerReading(isSupported = false, ambientTempCelsius = null))
            awaitClose { }
            return@callbackFlow
        }

        trySend(ThermometerReading(isSupported = true, ambientTempCelsius = null))
        var lastEmitMs = 0L
        var lastValue = Float.NaN

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_AMBIENT_TEMPERATURE && event.values.isNotEmpty()) {
                    val value = event.values[0]
                    if (value.isNaN()) return
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastEmitMs < 350L && !lastValue.isNaN() && abs(value - lastValue) < 0.1f) {
                        return
                    }
                    lastEmitMs = now
                    lastValue = value
                    trySend(ThermometerReading(isSupported = true, ambientTempCelsius = value))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    @SuppressLint("MissingPermission")
    fun observeDecibel(
        hasPermission: Boolean,
        isForeground: Boolean
    ): Flow<DecibelReading> = flow {
        val micFeature = isMicrophoneFeaturePresent()
        if (!micFeature) {
            emit(DecibelReading(isHardwareSupported = false, decibelDb = null))
            return@flow
        }

        if (!hasPermission || !isForeground) {
            emit(DecibelReading(isHardwareSupported = true, decibelDb = null))
            return@flow
        }

        val recorderAndRate = createAudioRecord()
        if (recorderAndRate == null) {
            emit(DecibelReading(isHardwareSupported = false, decibelDb = null))
            return@flow
        }

        val (audioRecord, bufferSamples) = recorderAndRate
        emit(DecibelReading(isHardwareSupported = true, decibelDb = null))

        val buffer = ShortArray(bufferSamples)
        var smoothedDb: Float? = null

        try {
            audioRecord.startRecording()
            while (currentCoroutineContext().isActive) {
                val read = audioRecord.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var sumSquares = 0.0
                    for (i in 0 until read) {
                        val s = buffer[i].toDouble()
                        sumSquares += s * s
                    }
                    val rms = sqrt(sumSquares / read)
                    val safeRms = max(rms, 1.0)
                    // Calibrated approximation for 16-bit PCM -> dB SPL
                    val instantDb = (96.0 + 20.0 * log10(safeRms / 32767.0))
                        .toFloat()
                        .coerceIn(20f, 115f)
                    val nextDb = smoothedDb?.let { prev ->
                        prev * 0.68f + instantDb * 0.32f
                    } ?: instantDb
                    smoothedDb = nextDb
                    emit(DecibelReading(isHardwareSupported = true, decibelDb = nextDb))
                }
                delay(120L)
            }
        } catch (_: SecurityException) {
            emit(DecibelReading(isHardwareSupported = true, decibelDb = null))
        } catch (_: Throwable) {
            emit(DecibelReading(isHardwareSupported = false, decibelDb = null))
        } finally {
            runCatching {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
            }
            runCatching { audioRecord.release() }
        }
    }.flowOn(Dispatchers.IO)

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(): Pair<AudioRecord, Int>? {
        val sampleRates = intArrayOf(44100, 16000, 8000)
        for (rate in sampleRates) {
            val minBytes = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBytes == AudioRecord.ERROR || minBytes == AudioRecord.ERROR_BAD_VALUE || minBytes <= 0) {
                continue
            }
            val frameSamples = max(rate / 10, minBytes / 2)
            val bufferBytes = frameSamples * 2
            val record = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
            } catch (_: Throwable) {
                null
            }
            if (record != null) {
                if (record.state == AudioRecord.STATE_INITIALIZED) {
                    return record to frameSamples
                } else {
                    runCatching { record.release() }
                }
            }
        }
        return null
    }
}
