package de.achalmgucker.aautodemo.car

import android.location.Location
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.car.app.annotations.ExperimentalCarApi
import androidx.car.app.hardware.common.CarUnit
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.info.Accelerometer
import androidx.car.app.hardware.info.CarHardwareLocation
import androidx.car.app.hardware.info.Compass
import androidx.car.app.hardware.info.EnergyLevel
import androidx.car.app.hardware.info.EnergyProfile
import androidx.car.app.hardware.info.EvStatus
import androidx.car.app.hardware.info.ExteriorDimensions
import androidx.car.app.hardware.info.Gyroscope
import androidx.car.app.hardware.info.Mileage
import androidx.car.app.hardware.info.Model
import androidx.car.app.hardware.info.Speed
import androidx.car.app.hardware.info.TollCard
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.data.CarSensorGroup
import de.achalmgucker.aautodemo.data.SensorReading
import de.achalmgucker.aautodemo.data.SensorSource
import de.achalmgucker.aautodemo.ui.ValueFormatter
import java.util.Locale

/**
 * Wandelt die Datenobjekte der Car App Library (CarInfo/CarSensors) in [SensorReading]s um.
 *
 * Jeder `CarValue` wird zu einem eigenen Eintrag. Werte mit Status UNKNOWN, UNAVAILABLE oder
 * UNIMPLEMENTED werden als nicht verfügbar markiert, aber nicht weggelassen.
 *
 * @param str löst String-Ressourcen auf (in der App `carContext::getString`, in Tests ein Fake)
 */
@OptIn(ExperimentalCarApi::class)
class CarReadingMapper(
    private val str: (Int) -> String,
    private val locale: Locale = Locale.getDefault(),
) {

    /** Schlüssel aller Fahrzeugwerte in Anzeigereihenfolge. */
    object Keys {
        const val MANUFACTURER = "car-model-manufacturer"
        const val MODEL_NAME = "car-model-name"
        const val MODEL_YEAR = "car-model-year"
        const val DIMENSIONS = "car-dimensions"
        const val FUEL_TYPES = "car-fuel-types"
        const val EV_CONNECTORS = "car-ev-connectors"
        const val BATTERY = "car-battery"
        const val FUEL = "car-fuel"
        const val ENERGY_LOW = "car-energy-low"
        const val RANGE = "car-range"
        const val RANGE_UNIT = "car-range-unit"
        const val SPEED_RAW = "car-speed-raw"
        const val SPEED_DISPLAY = "car-speed-display"
        const val SPEED_UNIT = "car-speed-unit"
        const val ODOMETER = "car-odometer"
        const val ODOMETER_UNIT = "car-odometer-unit"
        const val TOLL = "car-toll"
        const val EV_PORT_OPEN = "car-ev-port-open"
        const val EV_PORT_CONNECTED = "car-ev-port-connected"
        const val ACCELEROMETER = "car-accelerometer"
        const val GYROSCOPE = "car-gyroscope"
        const val COMPASS = "car-compass"
        const val LOCATION = "car-location"
    }

    /**
     * Platzhalter für alle Werte, damit Gruppen und Zeilenanzahl schon vor dem ersten
     * Callback feststehen.
     *
     * @param exteriorDimensionsSupported Car API Level ≥ 7
     */
    fun placeholders(exteriorDimensionsSupported: Boolean): List<SensorReading> = buildList {
        addAll(model(Model.Builder().build()))
        add(exteriorDimensions(if (exteriorDimensionsSupported) ExteriorDimensions() else null))
        addAll(energyProfile(EnergyProfile.Builder().build()))
        addAll(energyLevel(EnergyLevel.Builder().build()))
        addAll(speed(Speed.Builder().build()))
        addAll(mileage(Mileage.Builder().build()))
        add(tollCard(TollCard.Builder().build()))
        addAll(evStatus(EvStatus.Builder().build()))
        add(accelerometer(Accelerometer(CarValue.UNKNOWN_FLOAT_LIST)))
        add(gyroscope(Gyroscope(CarValue.UNKNOWN_FLOAT_LIST)))
        add(compass(Compass(CarValue.UNKNOWN_FLOAT_LIST)))
        add(location(CarHardwareLocation(CarValue(null, 0, CarValue.STATUS_UNKNOWN))))
    }

    // ---------------------------------------------------------------- CarInfo

    fun model(model: Model): List<SensorReading> = listOf(
        text(Keys.MANUFACTURER, R.string.car_model_manufacturer, CarSensorGroup.VEHICLE, "CarInfo · Model",
            model.manufacturer) { it },
        text(Keys.MODEL_NAME, R.string.car_model_name, CarSensorGroup.VEHICLE, "CarInfo · Model",
            model.name) { it },
        text(Keys.MODEL_YEAR, R.string.car_model_year, CarSensorGroup.VEHICLE, "CarInfo · Model",
            model.year) { it.toString() },
    )

    /** @param dimensions `null`, wenn der Host die API nicht unterstützt (Car API < 7) */
    fun exteriorDimensions(dimensions: ExteriorDimensions?): SensorReading {
        val type = "CarInfo · ExteriorDimensions"
        if (dimensions == null) {
            return SensorReading(
                key = Keys.DIMENSIONS, name = str(R.string.car_dimensions), source = SensorSource.CAR,
                type = type, available = false, group = CarSensorGroup.VEHICLE,
            )
        }
        val value = dimensions.exteriorDimensions
        return numbers(Keys.DIMENSIONS, R.string.car_dimensions, CarSensorGroup.VEHICLE, type,
            CarValue(value.value?.map { it.toFloat() }, value.timestampMillis, value.status),
            unit = "mm", axisLabels = DIMENSION_LABELS, decimals = 0)
    }

    fun energyProfile(profile: EnergyProfile): List<SensorReading> = listOf(
        text(Keys.FUEL_TYPES, R.string.car_fuel_types, CarSensorGroup.ENERGY, "CarInfo · EnergyProfile",
            profile.fuelTypes) { list -> list.joinToString(", ") { fuelTypeName(it) } },
        text(Keys.EV_CONNECTORS, R.string.car_ev_connectors, CarSensorGroup.ENERGY, "CarInfo · EnergyProfile",
            profile.evConnectorTypes) { list -> list.joinToString(", ") { evConnectorName(it) } },
    )

    fun energyLevel(level: EnergyLevel): List<SensorReading> {
        val type = "CarInfo · EnergyLevel"
        return listOf(
            number(Keys.BATTERY, R.string.car_battery, CarSensorGroup.ENERGY, type,
                level.batteryPercent, "%", 0),
            number(Keys.FUEL, R.string.car_fuel, CarSensorGroup.ENERGY, type,
                level.fuelPercent, "%", 0),
            text(Keys.ENERGY_LOW, R.string.car_energy_low, CarSensorGroup.ENERGY, type,
                level.energyIsLow) { yesNo(it) },
            number(Keys.RANGE, R.string.car_range, CarSensorGroup.ENERGY, type,
                level.rangeRemainingMeters.map { metersToKm(it) }, "km", 0),
            text(Keys.RANGE_UNIT, R.string.car_range_unit, CarSensorGroup.ENERGY, type,
                level.distanceDisplayUnit) { unitName(it) },
        )
    }

    fun speed(speed: Speed): List<SensorReading> {
        val type = "CarInfo · Speed"
        return listOf(
            number(Keys.SPEED_RAW, R.string.car_speed_raw, CarSensorGroup.DRIVING, type,
                speed.rawSpeedMetersPerSecond.map { msToKmh(it) }, "km/h", 1),
            number(Keys.SPEED_DISPLAY, R.string.car_speed_display, CarSensorGroup.DRIVING, type,
                speed.displaySpeedMetersPerSecond.map { msToKmh(it) }, "km/h", 1),
            text(Keys.SPEED_UNIT, R.string.car_speed_unit, CarSensorGroup.DRIVING, type,
                speed.speedDisplayUnit) { unitName(it) },
        )
    }

    fun mileage(mileage: Mileage): List<SensorReading> {
        val type = "CarInfo · Mileage"
        return listOf(
            number(Keys.ODOMETER, R.string.car_odometer, CarSensorGroup.DRIVING, type,
                mileage.odometerMeters.map { metersToKm(it) }, "km", 1),
            text(Keys.ODOMETER_UNIT, R.string.car_odometer_unit, CarSensorGroup.DRIVING, type,
                mileage.distanceDisplayUnit) { unitName(it) },
        )
    }

    fun tollCard(tollCard: TollCard): SensorReading =
        text(Keys.TOLL, R.string.car_toll, CarSensorGroup.DRIVING, "CarInfo · TollCard",
            tollCard.cardState) { tollStateName(it) }

    fun evStatus(status: EvStatus): List<SensorReading> {
        val type = "CarInfo · EvStatus"
        return listOf(
            text(Keys.EV_PORT_OPEN, R.string.car_ev_port_open, CarSensorGroup.EV, type,
                status.evChargePortOpen) { yesNo(it) },
            text(Keys.EV_PORT_CONNECTED, R.string.car_ev_port_connected, CarSensorGroup.EV, type,
                status.evChargePortConnected) { yesNo(it) },
        )
    }

    // ---------------------------------------------------------------- CarSensors

    fun accelerometer(data: Accelerometer): SensorReading =
        numbers(Keys.ACCELEROMETER, R.string.car_accelerometer, CarSensorGroup.MOTION,
            "CarSensors · Accelerometer", data.forces, "m/s²", XYZ, 2)

    fun gyroscope(data: Gyroscope): SensorReading =
        numbers(Keys.GYROSCOPE, R.string.car_gyroscope, CarSensorGroup.MOTION,
            "CarSensors · Gyroscope", data.rotations, "rad/s", XYZ, 2)

    fun compass(data: Compass): SensorReading =
        numbers(Keys.COMPASS, R.string.car_compass, CarSensorGroup.MOTION,
            "CarSensors · Compass", data.orientations, "°", COMPASS_LABELS, 1)

    fun location(data: CarHardwareLocation): SensorReading =
        text(Keys.LOCATION, R.string.car_location, CarSensorGroup.LOCATION,
            "CarSensors · CarHardwareLocation", data.location) { formatLocation(it) }

    /** Markiert den Standort als nicht verfügbar (z. B. fehlende Berechtigung). */
    fun locationUnavailable(): SensorReading =
        location(CarHardwareLocation(CarValue(null, 0, CarValue.STATUS_UNAVAILABLE)))

    // ---------------------------------------------------------------- Umrechnungen

    fun formatLocation(location: Location): String {
        val lat = String.format(locale, "%.5f", location.latitude)
        val lon = String.format(locale, "%.5f", location.longitude)
        return if (location.hasAccuracy()) {
            "$lat, $lon (±${ValueFormatter.formatNumber(location.accuracy, 0, locale)} m)"
        } else {
            "$lat, $lon"
        }
    }

    fun yesNo(value: Boolean): String = str(if (value) R.string.yes else R.string.no)

    /** Kurzname einer [CarUnit]-Konstante (Entfernung, Geschwindigkeit, Volumen). */
    fun unitName(unit: Int): String = when (unit) {
        CarUnit.MILLIMETER -> "mm"
        CarUnit.METER -> "m"
        CarUnit.KILOMETER -> "km"
        CarUnit.MILE -> "mi"
        CarUnit.METERS_PER_SEC -> "m/s"
        CarUnit.KILOMETERS_PER_HOUR -> "km/h"
        CarUnit.MILES_PER_HOUR -> "mph"
        CarUnit.MILLILITER -> "ml"
        CarUnit.LITER -> "l"
        CarUnit.US_GALLON -> "gal (US)"
        CarUnit.IMPERIAL_GALLON -> "gal (UK)"
        else -> str(R.string.unknown)
    }

    fun tollStateName(state: Int): String = when (state) {
        TollCard.TOLLCARD_STATE_VALID -> str(R.string.toll_valid)
        TollCard.TOLLCARD_STATE_INVALID -> str(R.string.toll_invalid)
        TollCard.TOLLCARD_STATE_NOT_INSERTED -> str(R.string.toll_not_inserted)
        else -> str(R.string.unknown)
    }

    fun fuelTypeName(type: Int): String = when (type) {
        EnergyProfile.FUEL_TYPE_UNLEADED -> str(R.string.fuel_unleaded)
        EnergyProfile.FUEL_TYPE_LEADED -> str(R.string.fuel_leaded)
        EnergyProfile.FUEL_TYPE_DIESEL_1 -> str(R.string.fuel_diesel_1)
        EnergyProfile.FUEL_TYPE_DIESEL_2 -> str(R.string.fuel_diesel_2)
        EnergyProfile.FUEL_TYPE_BIODIESEL -> str(R.string.fuel_biodiesel)
        EnergyProfile.FUEL_TYPE_E85 -> str(R.string.fuel_e85)
        EnergyProfile.FUEL_TYPE_LPG -> str(R.string.fuel_lpg)
        EnergyProfile.FUEL_TYPE_CNG -> str(R.string.fuel_cng)
        EnergyProfile.FUEL_TYPE_LNG -> str(R.string.fuel_lng)
        EnergyProfile.FUEL_TYPE_ELECTRIC -> str(R.string.fuel_electric)
        EnergyProfile.FUEL_TYPE_HYDROGEN -> str(R.string.fuel_hydrogen)
        EnergyProfile.FUEL_TYPE_OTHER -> str(R.string.other)
        else -> str(R.string.unknown)
    }

    fun evConnectorName(type: Int): String = when (type) {
        EnergyProfile.EVCONNECTOR_TYPE_J1772 -> "J1772 (Typ 1)"
        EnergyProfile.EVCONNECTOR_TYPE_MENNEKES -> "Mennekes (Typ 2)"
        EnergyProfile.EVCONNECTOR_TYPE_CHADEMO -> "CHAdeMO"
        EnergyProfile.EVCONNECTOR_TYPE_COMBO_1 -> "CCS 1"
        EnergyProfile.EVCONNECTOR_TYPE_COMBO_2 -> "CCS 2"
        EnergyProfile.EVCONNECTOR_TYPE_TESLA_ROADSTER -> "Tesla Roadster"
        EnergyProfile.EVCONNECTOR_TYPE_TESLA_HPWC -> "Tesla HPWC"
        EnergyProfile.EVCONNECTOR_TYPE_TESLA_SUPERCHARGER -> "Tesla Supercharger"
        EnergyProfile.EVCONNECTOR_TYPE_GBT -> "GB/T"
        EnergyProfile.EVCONNECTOR_TYPE_GBT_DC -> "GB/T DC"
        EnergyProfile.EVCONNECTOR_TYPE_SCAME -> "Scame"
        EnergyProfile.EVCONNECTOR_TYPE_OTHER -> str(R.string.other)
        else -> str(R.string.unknown)
    }

    // ---------------------------------------------------------------- Hilfsfunktionen

    private fun <T : Any> text(
        key: String, @StringRes nameRes: Int, group: CarSensorGroup, type: String,
        value: CarValue<T>, toText: (T) -> String,
    ): SensorReading {
        val v = value.value
        val ok = isAvailable(value)
        return SensorReading(
            key = key, name = str(nameRes), source = SensorSource.CAR, type = type,
            available = ok, timestamp = value.timestampMillis,
            text = if (ok && v != null) toText(v) else null, group = group,
        )
    }

    private fun number(
        key: String, @StringRes nameRes: Int, group: CarSensorGroup, type: String,
        value: CarValue<Float>, unit: String?, decimals: Int,
    ): SensorReading = numbers(key, nameRes, group, type,
        CarValue(value.value?.let { listOf(it) }, value.timestampMillis, value.status),
        unit, null, decimals)

    private fun numbers(
        key: String, @StringRes nameRes: Int, group: CarSensorGroup, type: String,
        value: CarValue<List<Float>>, unit: String?, axisLabels: List<String>?, decimals: Int,
    ): SensorReading {
        val ok = isAvailable(value) && !value.value.isNullOrEmpty()
        return SensorReading(
            key = key, name = str(nameRes), source = SensorSource.CAR, type = type,
            values = if (ok) value.value.orEmpty() else emptyList(), unit = unit,
            available = ok, timestamp = value.timestampMillis, axisLabels = axisLabels,
            group = group, decimals = decimals,
        )
    }

    private fun <T, R> CarValue<T>.map(transform: (T) -> R): CarValue<R> =
        CarValue(value?.let(transform), timestampMillis, status)

    companion object {
        private val XYZ = listOf("x", "y", "z")
        private val COMPASS_LABELS = listOf("Kurs", "Nick", "Roll")
        private val DIMENSION_LABELS = listOf("H", "L", "B", "B+Sp", "Rst", "SpV", "SpH", "Wk")

        /** Nur Status SUCCESS mit Wert gilt als verfügbar (UNKNOWN/UNAVAILABLE/UNIMPLEMENTED nicht). */
        fun isAvailable(value: CarValue<*>): Boolean =
            value.status == CarValue.STATUS_SUCCESS && value.value != null

        fun msToKmh(metersPerSecond: Float): Float = metersPerSecond * 3.6f
        fun metersToKm(meters: Float): Float = meters / 1000f
    }
}
