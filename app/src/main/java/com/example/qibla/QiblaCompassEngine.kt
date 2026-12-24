package com.example.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class CompassAccuracy {
    HIGH,
    MEDIUM,
    LOW,
    UNAVAILABLE
}

@Immutable
data class QiblaCompassReading(
    val azimuthDegrees: Float = 0f,
    val qiblaBearingDegrees: Float = 136f,
    val distanceKm: Double = 0.0,
    val accuracy: CompassAccuracy = CompassAccuracy.MEDIUM,
    val sensorAvailable: Boolean = true,
    val declinationDegrees: Float = 0f
) {
    /** Signed angle in (-180, +180]: positive means turn right (clockwise), negative means turn left. */
    val relativeDeltaDegrees: Float
        get() = QiblaMath.shortestAngleDelta(azimuthDegrees, qiblaBearingDegrees)

    val isAligned: Boolean
        get() = sensorAvailable && abs(relativeDeltaDegrees) <= 5f
}

object QiblaMath {
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Calculates the initial great-circle bearing (clockwise from True North, 0..360°)
     * from the given coordinates to the Kaaba in Makkah.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearing = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return bearing.toFloat()
    }

    /**
     * Haversine great-circle distance in kilometers from the user's location to the Kaaba.
     */
    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Shortest signed angular delta from [fromDeg] to [toDeg] in (-180, +180].
     */
    fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
        var delta = ((toDeg - fromDeg) % 360f + 540f) % 360f - 180f
        if (delta <= -180f) delta += 360f
        return delta
    }

    fun normalizeDegrees(deg: Float): Float = ((deg % 360f) + 360f) % 360f

    fun cardinalDirection(degrees: Float, isArabic: Boolean): String {
        val index = (((normalizeDegrees(degrees) + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
        return if (isArabic) {
            when (index) {
                0 -> "ش"
                1 -> "ش ق"
                2 -> "ق"
                3 -> "ج ق"
                4 -> "ج"
                5 -> "ج غ"
                6 -> "غ"
                else -> "ش غ"
            }
        } else {
            when (index) {
                0 -> "N"
                1 -> "NE"
                2 -> "E"
                3 -> "SE"
                4 -> "S"
                5 -> "SW"
                6 -> "W"
                else -> "NW"
            }
        }
    }

    fun formatDegreeInt(degrees: Float): Int = normalizeDegrees(degrees).roundToInt() % 360
}

/**
 * Emits real-time, True-North-corrected, screen-rotation-remapped Qibla compass readings
 * using Android hardware sensors (Rotation Vector with Accelerometer + Magnetometer fallback).
 * Sensors are automatically unregistered when the Flow collector cancels (tab switched or paused).
 */
fun observeQiblaCompass(
    context: Context,
    latitude: Double,
    longitude: Double
): Flow<QiblaCompassReading> = callbackFlow {
    val appContext = context.applicationContext
    val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val displayManager = appContext.getSystemService(DisplayManager::class.java)

    val qiblaBearing = QiblaMath.calculateQiblaBearing(latitude, longitude)
    val distanceKm = QiblaMath.distanceToKaabaKm(latitude, longitude)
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

    if (sensorManager == null) {
        trySend(
            QiblaCompassReading(
                azimuthDegrees = 0f,
                qiblaBearingDegrees = qiblaBearing,
                distanceKm = distanceKm,
                accuracy = CompassAccuracy.UNAVAILABLE,
                sensorAvailable = false,
                declinationDegrees = declination
            )
        )
        awaitClose { }
        return@callbackFlow
    }

    val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magnetometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val useRotationVector = rotationVectorSensor != null
    val useAccelMag = !useRotationVector && accelerometerSensor != null && magnetometerSensor != null

    if (!useRotationVector && !useAccelMag) {
        trySend(
            QiblaCompassReading(
                azimuthDegrees = 0f,
                qiblaBearingDegrees = qiblaBearing,
                distanceKm = distanceKm,
                accuracy = CompassAccuracy.UNAVAILABLE,
                sensorAvailable = false,
                declinationDegrees = declination
            )
        )
        awaitClose { }
        return@callbackFlow
    }

    val rotationMatrix = FloatArray(9)
    val remappedMatrix = FloatArray(9)
    val orientation = FloatArray(3)
    val gravity = FloatArray(3)
    val geomagnetic = FloatArray(3)
    var hasGravity = false
    var hasGeomagnetic = false

    var smoothedAzimuth: Float? = null
    var lastEmittedAzimuth = -999f
    var lastEmitTimeMs = 0L
    var currentAccuracy = CompassAccuracy.MEDIUM

    // Emit initial state immediately so UI renders without waiting for first sensor tick
    trySend(
        QiblaCompassReading(
            azimuthDegrees = 0f,
            qiblaBearingDegrees = qiblaBearing,
            distanceKm = distanceKm,
            accuracy = currentAccuracy,
            sensorAvailable = true,
            declinationDegrees = declination
        )
    )

    fun mapAccuracy(sensorStatus: Int): CompassAccuracy = when (sensorStatus) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
        else -> CompassAccuracy.LOW
    }

    fun emitFromRotationMatrix() {
        val displayRotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            ?: Surface.ROTATION_0
        val (axisX, axisY) = when (displayRotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }

        val matrixToUse = if (axisX == SensorManager.AXIS_X && axisY == SensorManager.AXIS_Y) {
            rotationMatrix
        } else {
            SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
            remappedMatrix
        }

        SensorManager.getOrientation(matrixToUse, orientation)
        val rawMagneticAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
        val rawTrueAzimuth = QiblaMath.normalizeDegrees(rawMagneticAzimuth + declination)

        val prev = smoothedAzimuth
        val next = if (prev == null) {
            rawTrueAzimuth
        } else {
            val delta = QiblaMath.shortestAngleDelta(prev, rawTrueAzimuth)
            QiblaMath.normalizeDegrees(prev + 0.18f * delta)
        }
        smoothedAzimuth = next

        val now = System.currentTimeMillis()
        val diffFromLast = abs(QiblaMath.shortestAngleDelta(lastEmittedAzimuth, next))
        if (lastEmittedAzimuth < 0f || diffFromLast >= 0.35f || now - lastEmitTimeMs >= 80L) {
            lastEmittedAzimuth = next
            lastEmitTimeMs = now
            trySend(
                QiblaCompassReading(
                    azimuthDegrees = next,
                    qiblaBearingDegrees = qiblaBearing,
                    distanceKm = distanceKm,
                    accuracy = currentAccuracy,
                    sensorAvailable = true,
                    declinationDegrees = declination
                )
            )
        }
    }

    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    emitFromRotationMatrix()
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    if (!hasGravity) {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    } else {
                        for (i in 0..2) {
                            gravity[i] = 0.8f * gravity[i] + 0.2f * event.values[i]
                        }
                    }
                    if (hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        emitFromRotationMatrix()
                    }
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    if (!hasGeomagnetic) {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeomagnetic = true
                    } else {
                        for (i in 0..2) {
                            geomagnetic[i] = 0.8f * geomagnetic[i] + 0.2f * event.values[i]
                        }
                    }
                    if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        emitFromRotationMatrix()
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            if (sensor == null) return
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                val mapped = mapAccuracy(accuracy)
                if (mapped != currentAccuracy) {
                    currentAccuracy = mapped
                    trySend(
                        QiblaCompassReading(
                            azimuthDegrees = smoothedAzimuth ?: 0f,
                            qiblaBearingDegrees = qiblaBearing,
                            distanceKm = distanceKm,
                            accuracy = currentAccuracy,
                            sensorAvailable = true,
                            declinationDegrees = declination
                        )
                    )
                }
            }
        }
    }

    if (useRotationVector) {
        sensorManager.registerListener(listener, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
        // Also listen to magnetometer accuracy changes if available so calibration status stays accurate
        if (magnetometerSensor != null) {
            sensorManager.registerListener(listener, magnetometerSensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
    } else {
        sensorManager.registerListener(listener, accelerometerSensor, SensorManager.SENSOR_DELAY_UI)
        sensorManager.registerListener(listener, magnetometerSensor, SensorManager.SENSOR_DELAY_UI)
    }

    awaitClose {
        sensorManager.unregisterListener(listener)
    }
}
