package de.achalmgucker.aautodemo.data

import androidx.annotation.StringRes
import de.achalmgucker.aautodemo.R

/** Herkunft eines Messwerts. */
enum class SensorSource { PHONE, CAR }

/** Gruppierung der Android-Auto-Werte für das Fahrzeugdisplay (wegen der Listenlimits). */
enum class CarSensorGroup(@param:StringRes val titleRes: Int) {
    VEHICLE(R.string.group_vehicle),
    ENERGY(R.string.group_energy),
    DRIVING(R.string.group_driving),
    EV(R.string.group_ev),
    MOTION(R.string.group_motion),
    LOCATION(R.string.group_location),
}

/**
 * Ein einzelner Sensor- bzw. Fahrzeugwert mit seinem zuletzt bekannten Zustand.
 *
 * @param key eindeutiger, stabiler Schlüssel innerhalb einer Quelle
 * @param name Anzeigename (Smartphone: Sensorname des Herstellers, Fahrzeug: lokalisierter Name)
 * @param source Herkunft des Werts
 * @param type lesbarer Sensortyp (z. B. "Gyroskop" oder "CarInfo · Speed")
 * @param values numerische Messwerte (Smartphone: komplettes `SensorEvent.values`)
 * @param unit Einheit der Werte
 * @param available `false`, wenn der Wert nicht geliefert werden kann
 *        (Fahrzeug: Status UNAVAILABLE/UNKNOWN/UNIMPLEMENTED; Smartphone: Registrierung fehlgeschlagen)
 * @param timestamp Zeitpunkt des Messwerts in ms seit Epoch, 0 = noch kein Messwert
 * @param text textueller Wert (z. B. Modellname, Mautkartenstatus); hat Vorrang vor [values]
 * @param axisLabels Beschriftungen der einzelnen Werte (z. B. x, y, z)
 * @param vendor Hersteller des Sensors (nur Smartphone)
 * @param group Gruppe auf dem Fahrzeugdisplay (nur Fahrzeug)
 * @param decimals Nachkommastellen für die Anzeige
 */
data class SensorReading(
    val key: String,
    val name: String,
    val source: SensorSource,
    val type: String,
    val values: List<Float> = emptyList(),
    val unit: String? = null,
    val available: Boolean,
    val timestamp: Long = 0L,
    val text: String? = null,
    val axisLabels: List<String>? = null,
    val vendor: String? = null,
    val group: CarSensorGroup? = null,
    val decimals: Int = 2,
) {
    /** `true`, sobald ein Messwert (Zahl oder Text) vorliegt. */
    val hasValue: Boolean get() = text != null || values.isNotEmpty()
}
