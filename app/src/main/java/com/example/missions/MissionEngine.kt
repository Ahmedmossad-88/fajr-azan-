package com.example.missions

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.data.MissionDifficulty
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

data class MathProblem(
    val expression: String,
    val answer: Int
)

object MathProblemGenerator {
    fun generate(difficulty: MissionDifficulty, rng: Random = Random.Default): MathProblem {
        return when (difficulty) {
            MissionDifficulty.EASY -> {
                val a = rng.nextInt(11, 49)
                val b = rng.nextInt(7, 39)
                if (rng.nextBoolean()) {
                    MathProblem("$a + $b", a + b)
                } else {
                    val hi = maxOf(a, b)
                    val lo = minOf(a, b)
                    MathProblem("$hi - $lo", hi - lo)
                }
            }
            MissionDifficulty.MEDIUM -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val a = rng.nextInt(12, 29)
                        val b = rng.nextInt(3, 9)
                        val c = rng.nextInt(5, 35)
                        MathProblem("$a × $b + $c", a * b + c)
                    }
                    1 -> {
                        val a = rng.nextInt(35, 99)
                        val b = rng.nextInt(25, 89)
                        MathProblem("$a + $b", a + b)
                    }
                    else -> {
                        val a = rng.nextInt(11, 19)
                        val b = rng.nextInt(6, 13)
                        MathProblem("$a × $b", a * b)
                    }
                }
            }
            MissionDifficulty.HARD -> {
                val a = rng.nextInt(13, 39)
                val b = rng.nextInt(6, 14)
                val c = rng.nextInt(11, 75)
                if (rng.nextBoolean()) {
                    MathProblem("$a × $b + $c", a * b + c)
                } else {
                    val prod = a * b
                    val sub = rng.nextInt(9, minOf(prod - 5, 65))
                    MathProblem("$a × $b - $sub", prod - sub)
                }
            }
        }
    }

    fun generateBatch(difficulty: MissionDifficulty, count: Int): List<MathProblem> =
        List(count.coerceAtLeast(1)) { generate(difficulty) }
}

data class SensorPulse(
    val countDelta: Int = 0,
    val phaseLabel: String = "",
    val magnitude: Float = 0f,
    val usingHardwareStepSensor: Boolean = false
)

object MotionSensorTracker {

    fun hasAccelerometer(context: Context): Boolean =
        (context.getSystemService(Context.SENSOR_SERVICE) as SensorManager)
            .getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    fun observeShakes(context: Context): Flow<SensorPulse> = callbackFlow {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accel == null) {
            close()
            return@callbackFlow
        }
        var lastShakeMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                val isShake = gForce > 2.25f && (now - lastShakeMs) > 260L
                if (isShake) {
                    lastShakeMs = now
                    trySend(SensorPulse(countDelta = 1, magnitude = gForce))
                } else {
                    trySend(SensorPulse(countDelta = 0, magnitude = gForce))
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        awaitClose { sm.unregisterListener(listener) }
    }

    /**
     * Squat vertical motion cycle detector using smoothed acceleration magnitude.
     * Detects a downward dip followed by an upward rise with anti-jitter cooldown.
     */
    fun observeSquats(context: Context): Flow<SensorPulse> = callbackFlow {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accel == null) {
            close()
            return@callbackFlow
        }
        var filteredMag = SensorManager.GRAVITY_EARTH
        var wentDown = false
        var lastPhaseMs = 0L
        var lastRepMs = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val mag = sqrt(x * x + y * y + z * z)
                filteredMag = filteredMag * 0.72f + mag * 0.28f
                val deltaG = (filteredMag - SensorManager.GRAVITY_EARTH) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()

                when {
                    !wentDown && deltaG < -0.22f && (now - lastRepMs) > 700L -> {
                        wentDown = true
                        lastPhaseMs = now
                        trySend(SensorPulse(countDelta = 0, phaseLabel = "UP", magnitude = deltaG))
                    }
                    wentDown && deltaG > 0.20f && (now - lastPhaseMs) > 280L -> {
                        wentDown = false
                        lastRepMs = now
                        trySend(SensorPulse(countDelta = 1, phaseLabel = "DOWN", magnitude = deltaG))
                    }
                    else -> {
                        trySend(SensorPulse(countDelta = 0, phaseLabel = if (wentDown) "UP" else "DOWN", magnitude = deltaG))
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        awaitClose { sm.unregisterListener(listener) }
    }

    /**
     * Walk / Step counter preferring hardware TYPE_STEP_COUNTER, falling back smoothly
     * to an accelerometer step-peak detector when the coprocessor is unavailable.
     */
    fun observeSteps(context: Context): Flow<SensorPulse> = callbackFlow {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val stepSensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (stepSensor != null) {
            var baselineSteps = -1f
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val total = event.values[0]
                    if (baselineSteps < 0f) {
                        baselineSteps = total
                        trySend(SensorPulse(countDelta = 0, usingHardwareStepSensor = true))
                    } else {
                        val delta = (total - baselineSteps).toInt().coerceAtLeast(0)
                        if (delta > 0) {
                            baselineSteps = total
                            trySend(SensorPulse(countDelta = delta, usingHardwareStepSensor = true))
                        }
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            val registered = sm.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_FASTEST)
            if (registered) {
                trySend(SensorPulse(countDelta = 0, usingHardwareStepSensor = true))
                awaitClose { sm.unregisterListener(listener) }
                return@callbackFlow
            }
        }

        // Accelerometer fallback
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accel == null) {
            close()
            return@callbackFlow
        }
        var lastMag = SensorManager.GRAVITY_EARTH
        var lastStepMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val mag = sqrt(x * x + y * y + z * z)
                val diff = abs(mag - lastMag)
                lastMag = lastMag * 0.8f + mag * 0.2f
                val now = System.currentTimeMillis()
                if (diff > 2.8f && (now - lastStepMs) > 360L) {
                    lastStepMs = now
                    trySend(SensorPulse(countDelta = 1, magnitude = diff, usingHardwareStepSensor = false))
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        trySend(SensorPulse(countDelta = 0, usingHardwareStepSensor = false))
        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        awaitClose { sm.unregisterListener(listener) }
    }
}
