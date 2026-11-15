package de.achalmgucker.aautodemo.sensors

import android.hardware.Sensor
import de.achalmgucker.aautodemo.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneSensorTypesTest {

    @Test
    fun `beschleunigungssensor hat einheit und xyz`() {
        val info = PhoneSensorTypes.info(Sensor.TYPE_ACCELEROMETER)!!
        assertEquals(R.string.sensor_accelerometer, info.nameRes)
        assertEquals("m/s²", info.unit)
        assertEquals(listOf("x", "y", "z"), info.axisLabels)
    }

    @Test
    fun `unkalibrierte sensoren haben bias-werte`() {
        assertEquals(6, PhoneSensorTypes.info(Sensor.TYPE_GYROSCOPE_UNCALIBRATED)!!.axisLabels!!.size)
        assertEquals(6, PhoneSensorTypes.info(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED)!!.axisLabels!!.size)
    }

    @Test
    fun `einzelwert-sensoren ohne achsbeschriftung`() {
        val light = PhoneSensorTypes.info(Sensor.TYPE_LIGHT)!!
        assertEquals("lx", light.unit)
        assertNull(light.axisLabels)
        assertEquals(0, light.decimals)
    }

    @Test
    fun `unbekannte typen liefern null`() {
        assertNull(PhoneSensorTypes.info(65_536)) // Herstellerspezifisch (TYPE_DEVICE_PRIVATE_BASE)
    }

    @Test
    fun `alle standardtypen bis api 33 sind abgedeckt`() {
        @Suppress("DEPRECATION")
        val expected = setOf(
            Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_ORIENTATION,
            Sensor.TYPE_GYROSCOPE, Sensor.TYPE_LIGHT, Sensor.TYPE_PRESSURE, Sensor.TYPE_TEMPERATURE,
            Sensor.TYPE_PROXIMITY, Sensor.TYPE_GRAVITY, Sensor.TYPE_LINEAR_ACCELERATION,
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_RELATIVE_HUMIDITY, Sensor.TYPE_AMBIENT_TEMPERATURE,
            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED, Sensor.TYPE_GAME_ROTATION_VECTOR,
            Sensor.TYPE_GYROSCOPE_UNCALIBRATED, Sensor.TYPE_SIGNIFICANT_MOTION, Sensor.TYPE_STEP_DETECTOR,
            Sensor.TYPE_STEP_COUNTER, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR, Sensor.TYPE_HEART_RATE,
            Sensor.TYPE_POSE_6DOF, Sensor.TYPE_STATIONARY_DETECT, Sensor.TYPE_MOTION_DETECT,
            Sensor.TYPE_HEART_BEAT, Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT,
            Sensor.TYPE_ACCELEROMETER_UNCALIBRATED, Sensor.TYPE_HINGE_ANGLE, Sensor.TYPE_HEAD_TRACKER,
            Sensor.TYPE_ACCELEROMETER_LIMITED_AXES, Sensor.TYPE_GYROSCOPE_LIMITED_AXES,
            Sensor.TYPE_ACCELEROMETER_LIMITED_AXES_UNCALIBRATED,
            Sensor.TYPE_GYROSCOPE_LIMITED_AXES_UNCALIBRATED, Sensor.TYPE_HEADING,
        )
        assertTrue((expected - PhoneSensorTypes.knownTypes).isEmpty())
    }
}
