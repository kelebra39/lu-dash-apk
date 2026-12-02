package com.example.connectivity

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class PhoneSensorData(
    val headingDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val lateralG: Float = 0f,
    val longitudinalG: Float = 0f,
    val hasCompassSensor: Boolean = false,
    val hasAccelSensor: Boolean = false
)

class PhoneSensorProvider(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val linearAccelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _sensorData = MutableStateFlow(
        PhoneSensorData(
            hasCompassSensor = rotationSensor != null || (accelSensor != null && magSensor != null),
            hasAccelSensor = linearAccelSensor != null || accelSensor != null
        )
    )
    val sensorData: StateFlow<PhoneSensorData> = _sensorData.asStateFlow()

    private val rawMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val lastAccel = FloatArray(3)
    private val lastMag = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false
    private var isStarted = false

    // Latest world "Up" vector expressed in screen coordinates (x=right, y=up, z=out-of-screen)
    @Volatile
    private var currentUpVec = floatArrayOf(0f, 0f, 1f)

    // Calibrated zero-plane "Vehicle Up" unit vector in screen coordinates
    @Volatile
    private var zeroUpVec: FloatArray? = null

    fun start() {
        if (isStarted) return
        isStarted = true
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        if (rotationSensor == null) {
            accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        }
        linearAccelSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        sensorManager.unregisterListener(this)
    }

    /**
     * Captures the current physical mounting orientation of the phone/tablet as the 0° / 0° level horizon.
     * Works smoothly at any angle (flat, tilted 45°, or upright 85° on the dashboard).
     */
    fun captureZeroReference(): FloatArray {
        val snap = normalize(currentUpVec)
        zeroUpVec = snap
        recomputeFromUpVector(snap, _sensorData.value.headingDeg)
        return snap.copyOf()
    }

    fun restoreZeroReference(hasZero: Boolean, x: Float, y: Float, z: Float) {
        zeroUpVec = if (hasZero) normalize(floatArrayOf(x, y, z)) else null
        recomputeFromUpVector(currentUpVec, _sensorData.value.headingDeg)
    }

    fun clearZeroReference() {
        zeroUpVec = null
        recomputeFromUpVector(currentUpVec, _sensorData.value.headingDeg)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rawMatrix, event.values)
                processRotationMatrix(rawMatrix)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, lastAccel, 0, 3)
                hasAccel = true
                updateFallbackOrientation()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, lastMag, 0, 3)
                hasMag = true
                updateFallbackOrientation()
            }
            Sensor.TYPE_LINEAR_ACCELERATION -> {
                val gx = (event.values[0] / 9.81f).coerceIn(-1.5f, 1.5f)
                val gy = (event.values[1] / 9.81f).coerceIn(-1.5f, 1.5f)
                _sensorData.value = _sensorData.value.copy(
                    lateralG = if (abs(gx) < 0.02f) 0f else gx,
                    longitudinalG = if (abs(gy) < 0.02f) 0f else gy
                )
            }
        }
    }

    private fun updateFallbackOrientation() {
        if (hasAccel) {
            if (hasMag && SensorManager.getRotationMatrix(rawMatrix, null, lastAccel, lastMag)) {
                processRotationMatrix(rawMatrix)
            } else {
                // Even without a magnetometer, accelerometer directly gives gravity/Up in device frame
                val norm = normalize(remapAccelToScreen(lastAccel))
                currentUpVec = norm
                recomputeFromUpVector(norm, _sensorData.value.headingDeg)
            }
        }
    }

    private fun processRotationMatrix(matrix: FloatArray) {
        val (axisX, axisY) = getScreenRemapAxes()
        SensorManager.remapCoordinateSystem(matrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientationAngles)
        val azimuthDeg = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat() + 360f) % 360f)

        // Third row of remapped rotation matrix = Earth Up vector in screen coordinates
        val up = normalize(floatArrayOf(remappedMatrix[6], remappedMatrix[7], remappedMatrix[8]))
        currentUpVec = up
        recomputeFromUpVector(up, smoothAngle(_sensorData.value.headingDeg, azimuthDeg))
    }

    private fun recomputeFromUpVector(up: FloatArray, heading: Float) {
        val base = zeroUpVec
        val (pitch, roll) = if (base != null) {
            // Build orthonormal vehicle basis from the calibrated "Vehicle Up" (base):
            // 1. Vehicle Right = projection of screen +X (1,0,0) perpendicular to base
            var rx = 1f - base[0] * base[0]
            var ry = -base[1] * base[0]
            var rz = -base[2] * base[0]
            val rLen = sqrt(rx * rx + ry * ry + rz * rz)
            if (rLen > 0.05f) {
                rx /= rLen; ry /= rLen; rz /= rLen
            } else {
                rx = 0f; ry = 0f; rz = 1f
            }
            // 2. Vehicle Forward = cross(base, right)
            val fx = base[1] * rz - base[2] * ry
            val fy = base[2] * rx - base[0] * rz
            val fz = base[0] * ry - base[1] * rx

            val dotUp = (up[0] * base[0] + up[1] * base[1] + up[2] * base[2]).coerceIn(-1f, 1f)
            val dotFwd = up[0] * fx + up[1] * fy + up[2] * fz
            val dotRight = up[0] * rx + up[1] * ry + up[2] * rz

            val pDeg = (-atan2(dotFwd.toDouble(), dotUp.toDouble()) * (180.0 / PI)).toFloat()
            val rDeg = (-atan2(dotRight.toDouble(), dotUp.toDouble()) * (180.0 / PI)).toFloat()
            pDeg.coerceIn(-45f, 45f) to rDeg.coerceIn(-45f, 45f)
        } else {
            // Raw level relative to Earth horizontal (Z_screen or Y_screen depending on orientation)
            val pDeg = (atan2(up[1].toDouble(), up[2].toDouble()) * (180.0 / PI)).toFloat()
            val rDeg = (-atan2(up[0].toDouble(), sqrt(up[1] * up[1] + up[2] * up[2]).toDouble()) * (180.0 / PI)).toFloat()
            pDeg.coerceIn(-45f, 45f) to rDeg.coerceIn(-45f, 45f)
        }

        _sensorData.value = _sensorData.value.copy(
            headingDeg = heading,
            pitchDeg = if (abs(pitch) < 0.35f) 0f else pitch,
            rollDeg = if (abs(roll) < 0.35f) 0f else roll
        )
    }

    @Suppress("DEPRECATION")
    private fun getScreenRemapAxes(): Pair<Int, Int> {
        val rot = runCatching { windowManager.defaultDisplay?.rotation }.getOrNull() ?: Surface.ROTATION_0
        return when (rot) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
    }

    @Suppress("DEPRECATION")
    private fun remapAccelToScreen(v: FloatArray): FloatArray {
        val rot = runCatching { windowManager.defaultDisplay?.rotation }.getOrNull() ?: Surface.ROTATION_0
        return when (rot) {
            Surface.ROTATION_90 -> floatArrayOf(-v[1], v[0], v[2])
            Surface.ROTATION_180 -> floatArrayOf(-v[0], -v[1], v[2])
            Surface.ROTATION_270 -> floatArrayOf(v[1], -v[0], v[2])
            else -> floatArrayOf(v[0], v[1], v[2])
        }
    }

    private fun normalize(v: FloatArray): FloatArray {
        val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        return if (len > 1e-5f) floatArrayOf(v[0] / len, v[1] / len, v[2] / len) else floatArrayOf(0f, 0f, 1f)
    }

    private fun smoothAngle(prev: Float, next: Float): Float {
        var delta = next - prev
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return ((prev + delta * 0.25f) + 360f) % 360f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
