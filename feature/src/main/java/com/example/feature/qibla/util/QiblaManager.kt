package com.example.feature.qibla.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.*

class QiblaManager(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val hasCompassSensors: Boolean get() = accelerometer != null && magnetometer != null

    private var gravity = FloatArray(3)
    private var geomagnetic = FloatArray(3)

    // smoothing / state
    private var smoothedAzimuth: Float? = null

    // declination correction (magnetic -> true)
    private var declination: Float = 0f

    // Earth's field where the user is, in microtesla. Zero until a location is known.
    private var expectedField = 0f

    /** True while something magnetic nearby, or a badly uncalibrated sensor, makes any heading meaningless. */
    @Volatile
    var isFieldDisturbed: Boolean = false
        private set

    private var onRotationChanged: ((Float) -> Unit)? = null

    // sensor accuracy flow
    private val accuracyFlow = MutableStateFlow(SensorManager.SENSOR_STATUS_UNRELIABLE)
    private var gravityAt = 0L
    private var magneticAt = 0L

    fun getRotationFlow(): Flow<Float> = callbackFlow {
        if (!hasCompassSensors) { close(); return@callbackFlow }
        smoothedAzimuth = null
        gravityAt = 0L
        magneticAt = 0L
        accuracyFlow.value = SensorManager.SENSOR_STATUS_UNRELIABLE
        onRotationChanged = { rotation ->
            trySend(rotation)
        }
        
        try {
            check(sensorManager.registerListener(this@QiblaManager, accelerometer, SensorManager.SENSOR_DELAY_UI) &&
                sensorManager.registerListener(this@QiblaManager, magnetometer, SensorManager.SENSOR_DELAY_UI))
            awaitClose { }
        } finally {
            sensorManager.unregisterListener(this@QiblaManager)
            onRotationChanged = null
            accuracyFlow.value = SensorManager.SENSOR_STATUS_UNRELIABLE
        }
    }

    fun getAccuracyFlow(): Flow<Int> = accuracyFlow.asStateFlow()

    fun updateDeclinationFromLocation(lat: Double, lng: Double, alt: Double = 0.0) {
        val field = android.hardware.GeomagneticField(
            lat.toFloat(), lng.toFloat(), alt.toFloat(), System.currentTimeMillis()
        )
        declination = field.declination
        expectedField = field.fieldStrength / 1000f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            gravityAt = event.timestamp
            gravity = event.values.copyOf()
        }
        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            magneticAt = event.timestamp
            accuracyFlow.value = event.accuracy
            geomagnetic = event.values.copyOf()
            isFieldDisturbed = isMagneticFieldDisturbed(geomagnetic, expectedField)
        }

        // Samples from just one functioning sensor must never keep an old heading alive.
        if (gravityAt == 0L || magneticAt == 0L || abs(gravityAt - magneticAt) > 500_000_000L) return
        if (gravity.all { it == 0f } || geomagnetic.all { it == 0f }) return
        
        val r = FloatArray(9)
        val i = FloatArray(9)
        
        if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(remapForDisplay(r), orientation)
            val azimuthInRadians = orientation[0]
            val azimuthInDegrees = Math.toDegrees(azimuthInRadians.toDouble()).toFloat()
            // Standard sensor azimuth in degrees [0, 360) clockwise from magnetic north
            val magneticAz = ((azimuthInDegrees % 360f) + 360f) % 360f

            // apply declination to convert to true north
            var corrected = magneticAz + declination
            // normalize to 0..360
            corrected = ((corrected % 360f) + 360f) % 360f

            // smoothing on circular values
            val prev = smoothedAzimuth
            val smoothed = if (prev == null) {
                corrected
            } else {
                val delta = ((corrected - prev + 540f) % 360f) - 180f
                var next = prev + 0.25f * delta
                next = ((next % 360f) + 360f) % 360f
                next
            }
            smoothedAzimuth = smoothed
            onRotationChanged?.invoke(smoothed)
        }
    }

    /**
     * getOrientation() assumes the device's natural orientation. In landscape (or on tablets whose
     * natural orientation is landscape) the heading would be off by 90° or 180°, so remap the axes
     * for the current display rotation. Resolved lazily: the display can change while the screen is open.
     */
    private fun remapForDisplay(rotation: FloatArray): FloatArray {
        val displayRotation = runCatching {
            (context.getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager)
                ?.getDisplay(android.view.Display.DEFAULT_DISPLAY)?.rotation
        }.getOrNull() ?: return rotation
        val (axisX, axisY) = when (displayRotation) {
            android.view.Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            android.view.Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            android.view.Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> return rotation
        }
        val remapped = FloatArray(9)
        return if (SensorManager.remapCoordinateSystem(rotation, axisX, axisY, remapped)) remapped else rotation
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Accelerometer accuracy does not establish magnetic heading accuracy.
        // Do not let its callbacks dismiss the compass calibration warning.
        if (sensor?.type != Sensor.TYPE_MAGNETIC_FIELD) return
        accuracyFlow.value = accuracy
    }

    companion object {
        private const val KAABA_LAT = 21.4225
        private const val KAABA_LNG = 39.8262

        /** Compares the measured field strength with the one expected here; both in microtesla. */
        internal fun isMagneticFieldDisturbed(measured: FloatArray, expected: Float): Boolean {
            if (expected <= 0f || measured.size < 3) return false
            val strength = sqrt(measured[0] * measured[0] + measured[1] * measured[1] + measured[2] * measured[2])
            return strength < expected * 0.5f || strength > expected * 1.6f
        }

        fun calculateQiblaDirection(userLat: Double, userLng: Double): Float {
            val phi1 = Math.toRadians(userLat)
            val phi2 = Math.toRadians(KAABA_LAT)
            val deltaL = Math.toRadians(KAABA_LNG - userLng)

            val y = sin(deltaL) * cos(phi2)
            val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaL)
            
            var qibla = Math.toDegrees(atan2(y, x)).toFloat()
            if (qibla < 0) qibla += 360f
            return qibla
        }
    }
}
