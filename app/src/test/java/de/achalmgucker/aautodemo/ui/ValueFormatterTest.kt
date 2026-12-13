package de.achalmgucker.aautodemo.ui

import de.achalmgucker.aautodemo.data.SensorReading
import de.achalmgucker.aautodemo.data.SensorSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class ValueFormatterTest {

    private val de = Locale.GERMANY
    private val us = Locale.US

    private fun reading(
        values: List<Float> = emptyList(),
        text: String? = null,
        unit: String? = null,
        axisLabels: List<String>? = null,
        available: Boolean = true,
        decimals: Int = 2,
    ) = SensorReading(
        key = "k", name = "n", source = SensorSource.PHONE, type = "t", values = values, text = text,
        unit = unit, axisLabels = axisLabels, available = available, decimals = decimals,
    )

    @Test
    fun `einzelwert ohne beschriftung mit einheit`() {
        assertEquals("1013,3 hPa", ValueFormatter.format(reading(listOf(1013.25f), unit = "hPa", decimals = 1), de))
    }

    @Test
    fun `drei achsen mit beschriftung und deutschem dezimaltrennzeichen`() {
        val r = reading(listOf(0.123f, 9.81f, -0.03f), unit = "m/s²", axisLabels = listOf("x", "y", "z"))
        assertEquals("x=0,12  y=9,81  z=-0,03 m/s²", ValueFormatter.format(r, de))
    }

    @Test
    fun `englisches locale nutzt punkt`() {
        assertEquals("x=1.50  y=2.00", ValueFormatter.formatValues(listOf(1.5f, 2f), null, listOf("x", "y"), 2, us))
    }

    @Test
    fun `fehlende beschriftungen werden mit index ergaenzt`() {
        val r = reading(listOf(1f, 2f, 3f), axisLabels = listOf("x"), decimals = 0)
        assertEquals("x=1  v1=2  v2=3", ValueFormatter.format(r, de))
    }

    @Test
    fun `mehrere werte ohne beschriftung`() {
        assertEquals("v0=1  v1=2", ValueFormatter.formatValues(listOf(1f, 2f), null, null, 0, de))
    }

    @Test
    fun `unbekannte genauigkeit wird weggelassen`() {
        val labels = listOf("x", "cos", "±")
        assertEquals("x=-0,5  cos=0,7", ValueFormatter.formatValues(listOf(-0.5f, 0.7f, -1f), null, labels, 1, de))
    }

    @Test
    fun `bekannte genauigkeit wird angezeigt`() {
        val labels = listOf("Kurs", "±")
        assertEquals("Kurs=90,0  ±=5,0 °", ValueFormatter.formatValues(listOf(90f, 5f), "°", labels, 1, de))
        assertEquals("Kurs=90,0  ±=0,0 °", ValueFormatter.formatValues(listOf(90f, 0f), "°", labels, 1, de))
    }

    @Test
    fun `text hat vorrang und bekommt einheit`() {
        assertEquals("gültig", ValueFormatter.format(reading(listOf(1f), text = "gültig"), de))
        assertEquals("abc km", ValueFormatter.format(reading(text = "abc", unit = "km"), de))
    }

    @Test
    fun `nicht verfuegbar oder ohne wert liefert null`() {
        assertNull(ValueFormatter.format(reading(listOf(1f), available = false), de))
        assertNull(ValueFormatter.format(reading(), de))
    }

    @Test
    fun `gps-koordinaten mit himmelsrichtung und genauigkeit`() {
        assertEquals(
            "52,51627° N, 13,37770° O (±5 m)",
            ValueFormatter.formatCoordinates(52.516274, 13.377704, 4.6f, de),
        )
        assertEquals(
            "33.86880° S, 151.20930° W",
            ValueFormatter.formatCoordinates(-33.8688, -151.2093, null, us),
        )
    }

    @Test
    fun `nachkommastellen werden begrenzt und sonderwerte bleiben lesbar`() {
        assertEquals("3", ValueFormatter.formatNumber(3.4f, -1, de))
        assertEquals("NaN", ValueFormatter.formatNumber(Float.NaN, 2, de))
        assertEquals("Infinity", ValueFormatter.formatNumber(Float.POSITIVE_INFINITY, 2, de))
    }
}
