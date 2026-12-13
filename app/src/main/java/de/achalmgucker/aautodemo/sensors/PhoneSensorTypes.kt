package de.achalmgucker.aautodemo.sensors

import android.hardware.Sensor
import androidx.annotation.StringRes
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.ui.ValueFormatter

/**
 * Anzeigeinformationen zu einem Sensortyp.
 *
 * @param nameRes lesbarer (deutscher) Name des Typs
 * @param unit Einheit der Werte, `null` = ohne Einheit
 * @param axisLabels Beschriftung der einzelnen Werte in `SensorEvent.values`
 * @param decimals Nachkommastellen für die Anzeige
 */
data class SensorTypeInfo(
    @param:StringRes val nameRes: Int,
    val unit: String? = null,
    val axisLabels: List<String>? = null,
    val decimals: Int = 2,
)

/** Zuordnung der `Sensor.TYPE_*`-Konstanten zu Name, Einheit und Achsbeschriftung. */
object PhoneSensorTypes {

    private val XYZ = listOf("x", "y", "z")
    private val XYZ_BIAS = listOf("x", "y", "z", "Δx", "Δy", "Δz")
    private val XYZ_LIMITED = listOf("x", "y", "z", "x?", "y?", "z?")
    private val XYZ_LIMITED_UNCAL = listOf("x", "y", "z", "Δx", "Δy", "Δz", "x?", "y?", "z?")
    private val ROTATION = listOf("x", "y", "z", "cos", ValueFormatter.ACCURACY_LABEL)
    private val ORIENTATION = listOf("Azimut", "Nick", "Roll")
    private val POSE = listOf("qx", "qy", "qz", "qw", "tx", "ty", "tz", "Δqx", "Δqy", "Δqz", "Δqw",
        "Δtx", "Δty", "Δtz", "seq")
    private val HEAD = listOf("x", "y", "z", "vx", "vy", "vz", "id")

    private const val MS2 = "m/s²"
    private const val RADS = "rad/s"
    private const val UT = "µT"
    private const val DEG = "°"

    @Suppress("DEPRECATION")
    private val types: Map<Int, SensorTypeInfo> = mapOf(
        Sensor.TYPE_ACCELEROMETER to SensorTypeInfo(R.string.sensor_accelerometer, MS2, XYZ),
        Sensor.TYPE_ACCELEROMETER_UNCALIBRATED to
            SensorTypeInfo(R.string.sensor_accelerometer_uncalibrated, MS2, XYZ_BIAS),
        Sensor.TYPE_ACCELEROMETER_LIMITED_AXES to
            SensorTypeInfo(R.string.sensor_accelerometer_limited_axes, MS2, XYZ_LIMITED),
        Sensor.TYPE_ACCELEROMETER_LIMITED_AXES_UNCALIBRATED to
            SensorTypeInfo(R.string.sensor_accelerometer_limited_axes_uncalibrated, MS2, XYZ_LIMITED_UNCAL),
        Sensor.TYPE_MAGNETIC_FIELD to SensorTypeInfo(R.string.sensor_magnetic_field, UT, XYZ),
        Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED to
            SensorTypeInfo(R.string.sensor_magnetic_field_uncalibrated, UT, XYZ_BIAS),
        Sensor.TYPE_ORIENTATION to SensorTypeInfo(R.string.sensor_orientation, DEG, ORIENTATION, 1),
        Sensor.TYPE_GYROSCOPE to SensorTypeInfo(R.string.sensor_gyroscope, RADS, XYZ),
        Sensor.TYPE_GYROSCOPE_UNCALIBRATED to
            SensorTypeInfo(R.string.sensor_gyroscope_uncalibrated, RADS, XYZ_BIAS),
        Sensor.TYPE_GYROSCOPE_LIMITED_AXES to
            SensorTypeInfo(R.string.sensor_gyroscope_limited_axes, RADS, XYZ_LIMITED),
        Sensor.TYPE_GYROSCOPE_LIMITED_AXES_UNCALIBRATED to
            SensorTypeInfo(R.string.sensor_gyroscope_limited_axes_uncalibrated, RADS, XYZ_LIMITED_UNCAL),
        Sensor.TYPE_LIGHT to SensorTypeInfo(R.string.sensor_light, "lx", decimals = 0),
        Sensor.TYPE_PRESSURE to SensorTypeInfo(R.string.sensor_pressure, "hPa", decimals = 1),
        Sensor.TYPE_TEMPERATURE to SensorTypeInfo(R.string.sensor_temperature, "°C", decimals = 1),
        Sensor.TYPE_AMBIENT_TEMPERATURE to
            SensorTypeInfo(R.string.sensor_ambient_temperature, "°C", decimals = 1),
        Sensor.TYPE_PROXIMITY to SensorTypeInfo(R.string.sensor_proximity, "cm", decimals = 1),
        Sensor.TYPE_GRAVITY to SensorTypeInfo(R.string.sensor_gravity, MS2, XYZ),
        Sensor.TYPE_LINEAR_ACCELERATION to SensorTypeInfo(R.string.sensor_linear_acceleration, MS2, XYZ),
        Sensor.TYPE_ROTATION_VECTOR to SensorTypeInfo(R.string.sensor_rotation_vector, null, ROTATION, 3),
        Sensor.TYPE_GAME_ROTATION_VECTOR to
            SensorTypeInfo(R.string.sensor_game_rotation_vector, null, ROTATION, 3),
        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR to
            SensorTypeInfo(R.string.sensor_geomagnetic_rotation_vector, null, ROTATION, 3),
        Sensor.TYPE_RELATIVE_HUMIDITY to SensorTypeInfo(R.string.sensor_relative_humidity, "%", decimals = 1),
        Sensor.TYPE_SIGNIFICANT_MOTION to SensorTypeInfo(R.string.sensor_significant_motion, decimals = 0),
        Sensor.TYPE_STEP_DETECTOR to SensorTypeInfo(R.string.sensor_step_detector, decimals = 0),
        Sensor.TYPE_STEP_COUNTER to SensorTypeInfo(R.string.sensor_step_counter, decimals = 0),
        Sensor.TYPE_HEART_RATE to SensorTypeInfo(R.string.sensor_heart_rate, "bpm", decimals = 0),
        Sensor.TYPE_HEART_BEAT to SensorTypeInfo(R.string.sensor_heart_beat, decimals = 2),
        Sensor.TYPE_POSE_6DOF to SensorTypeInfo(R.string.sensor_pose_6dof, null, POSE, 3),
        Sensor.TYPE_STATIONARY_DETECT to SensorTypeInfo(R.string.sensor_stationary_detect, decimals = 0),
        Sensor.TYPE_MOTION_DETECT to SensorTypeInfo(R.string.sensor_motion_detect, decimals = 0),
        Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT to
            SensorTypeInfo(R.string.sensor_low_latency_offbody_detect, decimals = 0),
        Sensor.TYPE_HINGE_ANGLE to SensorTypeInfo(R.string.sensor_hinge_angle, DEG, decimals = 0),
        Sensor.TYPE_HEAD_TRACKER to SensorTypeInfo(R.string.sensor_head_tracker, null, HEAD, 3),
        Sensor.TYPE_HEADING to SensorTypeInfo(R.string.sensor_heading, DEG, listOf("Kurs", ValueFormatter.ACCURACY_LABEL), 1),
    )

    /** Infos zum Typ oder `null` für unbekannte (z. B. herstellerspezifische) Typen. */
    fun info(type: Int): SensorTypeInfo? = types[type]

    /** Alle bekannten Typen (für Tests). */
    val knownTypes: Set<Int> get() = types.keys
}
