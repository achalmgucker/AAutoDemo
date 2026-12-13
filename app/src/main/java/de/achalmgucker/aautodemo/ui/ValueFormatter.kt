package de.achalmgucker.aautodemo.ui

import de.achalmgucker.aautodemo.data.SensorReading
import java.util.Locale

/** Formatiert Messwerte für die Anzeige (Smartphone und Fahrzeugdisplay). */
object ValueFormatter {

    private const val VALUE_SEPARATOR = "  "

    /** Achsbeschriftung für die Genauigkeit eines Messwerts (z. B. Rotationsvektor, Kurs). */
    const val ACCURACY_LABEL = "±"

    /**
     * Liefert den formatierten Wert oder `null`, wenn kein (verfügbarer) Wert vorliegt.
     * Die Texte „nicht verfügbar“ und „noch kein Messwert“ setzt die UI aus den Ressourcen ein.
     */
    fun format(reading: SensorReading, locale: Locale = Locale.getDefault()): String? {
        if (!reading.available || !reading.hasValue) return null
        reading.text?.let { return withUnit(it, reading.unit) }
        return formatValues(reading.values, reading.unit, reading.axisLabels, reading.decimals, locale)
    }

    /**
     * Formatiert eine Werteliste, z. B. `x=0,12  y=9,81  z=0,03 m/s²`.
     * Ein einzelner Wert ohne Beschriftung wird nur als Zahl ausgegeben,
     * fehlende Beschriftungen erscheinen als `v<Index>`. Eine negative Genauigkeit
     * ([ACCURACY_LABEL]) bedeutet „unbekannt“ (Android liefert dann -1) und wird weggelassen.
     */
    fun formatValues(
        values: List<Float>,
        unit: String?,
        axisLabels: List<String>?,
        decimals: Int,
        locale: Locale = Locale.getDefault(),
    ): String {
        if (values.isEmpty()) return ""
        val numbers = values.map { formatNumber(it, decimals, locale) }
        val joined = if (numbers.size == 1 && axisLabels.isNullOrEmpty()) {
            numbers.first()
        } else {
            numbers.mapIndexedNotNull { i, n ->
                val label = axisLabels?.getOrNull(i) ?: "v$i"
                if (label == ACCURACY_LABEL && values[i] < 0f) null else "$label=$n"
            }.joinToString(VALUE_SEPARATOR)
        }
        return withUnit(joined, unit)
    }

    /**
     * Formatiert GPS-Koordinaten (WGS84, Dezimalgrad), z. B. `52,51627° N, 13,37770° O (±5 m)`.
     *
     * @param accuracyMeters horizontale Genauigkeit, `null` = unbekannt
     */
    fun formatCoordinates(
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float?,
        locale: Locale = Locale.getDefault(),
    ): String {
        val lat = String.format(locale, "%.5f° %s", kotlin.math.abs(latitude), if (latitude >= 0) "N" else "S")
        val lon = String.format(locale, "%.5f° %s", kotlin.math.abs(longitude), if (longitude >= 0) "O" else "W")
        val accuracy = accuracyMeters?.let { " (±${formatNumber(it, 0, locale)} m)" }.orEmpty()
        return "$lat, $lon$accuracy"
    }

    fun formatNumber(value: Float, decimals: Int, locale: Locale = Locale.getDefault()): String =
        if (value.isNaN() || value.isInfinite()) value.toString()
        else String.format(locale, "%.${decimals.coerceIn(0, 6)}f", value)

    private fun withUnit(value: String, unit: String?) =
        if (unit.isNullOrBlank()) value else "$value $unit"
}
