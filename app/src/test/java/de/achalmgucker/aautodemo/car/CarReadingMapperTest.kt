package de.achalmgucker.aautodemo.car

import androidx.annotation.OptIn
import androidx.car.app.annotations.ExperimentalCarApi
import androidx.car.app.hardware.common.CarUnit
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.info.Accelerometer
import androidx.car.app.hardware.info.EnergyLevel
import androidx.car.app.hardware.info.EnergyProfile
import androidx.car.app.hardware.info.EvStatus
import androidx.car.app.hardware.info.Mileage
import androidx.car.app.hardware.info.Model
import androidx.car.app.hardware.info.Speed
import androidx.car.app.hardware.info.TollCard
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.data.CarSensorGroup
import de.achalmgucker.aautodemo.data.SensorSource
import de.achalmgucker.aautodemo.ui.ValueFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

@OptIn(ExperimentalCarApi::class)
class CarReadingMapperTest {

    /** Fake-Ressourcenauflösung: liefert "#<id>". */
    private fun s(id: Int) = "#$id"
    private val mapper = CarReadingMapper(::s, Locale.GERMANY)

    private fun <T> ok(value: T) = CarValue(value, 1_000L, CarValue.STATUS_SUCCESS)
    private fun <T> status(status: Int) = CarValue<T>(null, 0L, status)

    @Test
    fun `geschwindigkeit wird in kmh umgerechnet`() {
        val readings = mapper.speed(
            Speed.Builder()
                .setRawSpeedMetersPerSecond(ok(10f))
                .setSpeedDisplayUnit(ok(CarUnit.KILOMETERS_PER_HOUR))
                .build()
        )
        val raw = readings.first { it.key == CarReadingMapper.Keys.SPEED_RAW }
        assertTrue(raw.available)
        assertEquals(36f, raw.values.single(), 0.001f)
        assertEquals("km/h", raw.unit)
        assertEquals(1_000L, raw.timestamp)
        assertEquals(SensorSource.CAR, raw.source)
        assertEquals(CarSensorGroup.DRIVING, raw.group)
        assertEquals("36,0 km/h", ValueFormatter.format(raw, Locale.GERMANY))

        assertEquals("km/h", readings.first { it.key == CarReadingMapper.Keys.SPEED_UNIT }.text)
        // Nicht gesetzter Wert (UNKNOWN) bleibt erhalten, aber nicht verfügbar.
        assertFalse(readings.first { it.key == CarReadingMapper.Keys.SPEED_DISPLAY }.available)
    }

    @Test
    fun `status unknown unavailable und unimplemented sind nicht verfuegbar`() {
        listOf(CarValue.STATUS_UNKNOWN, CarValue.STATUS_UNAVAILABLE, CarValue.STATUS_UNIMPLEMENTED).forEach {
            val reading = mapper.mileage(Mileage.Builder().setOdometerMeters(status(it)).build()).first()
            assertFalse("Status $it", reading.available)
            assertTrue(reading.values.isEmpty())
            assertNull(ValueFormatter.format(reading))
        }
    }

    @Test
    fun `erfolg ohne wert ist nicht verfuegbar`() {
        val reading = mapper.mileage(
            Mileage.Builder().setOdometerMeters(CarValue(null, 0L, CarValue.STATUS_SUCCESS)).build()
        ).first()
        assertFalse(reading.available)
    }

    @Test
    fun `kilometerstand in km`() {
        val reading = mapper.mileage(Mileage.Builder().setOdometerMeters(ok(123_456f)).build())
            .first { it.key == CarReadingMapper.Keys.ODOMETER }
        assertEquals(123.456f, reading.values.single(), 0.001f)
        assertEquals("km", reading.unit)
    }

    @Test
    fun `energiestand mit ja nein und reichweite`() {
        val readings = mapper.energyLevel(
            EnergyLevel.Builder()
                .setBatteryPercent(ok(80f))
                .setEnergyIsLow(ok(false))
                .setRangeRemainingMeters(ok(250_000f))
                .setDistanceDisplayUnit(ok(CarUnit.KILOMETER))
                .build()
        ).associateBy { it.key }
        assertEquals(80f, readings.getValue(CarReadingMapper.Keys.BATTERY).values.single())
        assertEquals("#${R.string.no}", readings.getValue(CarReadingMapper.Keys.ENERGY_LOW).text)
        assertEquals(250f, readings.getValue(CarReadingMapper.Keys.RANGE).values.single(), 0.001f)
        assertEquals("km", readings.getValue(CarReadingMapper.Keys.RANGE_UNIT).text)
        assertFalse(readings.getValue(CarReadingMapper.Keys.FUEL).available)
    }

    @Test
    fun `modell und energieprofil als text`() {
        val model = mapper.model(
            Model.Builder().setManufacturer(ok("ACME")).setName(ok("Roadster")).setYear(ok(2026)).build()
        ).associateBy { it.key }
        assertEquals("ACME", model.getValue(CarReadingMapper.Keys.MANUFACTURER).text)
        assertEquals("2026", model.getValue(CarReadingMapper.Keys.MODEL_YEAR).text)

        val profile = mapper.energyProfile(
            EnergyProfile.Builder()
                .setFuelTypes(ok(listOf(EnergyProfile.FUEL_TYPE_ELECTRIC, EnergyProfile.FUEL_TYPE_UNLEADED)))
                .setEvConnectorTypes(ok(listOf(EnergyProfile.EVCONNECTOR_TYPE_MENNEKES)))
                .build()
        ).associateBy { it.key }
        assertEquals(
            "#${R.string.fuel_electric}, #${R.string.fuel_unleaded}",
            profile.getValue(CarReadingMapper.Keys.FUEL_TYPES).text,
        )
        assertEquals("Mennekes (Typ 2)", profile.getValue(CarReadingMapper.Keys.EV_CONNECTORS).text)
    }

    @Test
    fun `mautkarte und ev-status`() {
        val toll = mapper.tollCard(TollCard.Builder().setCardState(ok(TollCard.TOLLCARD_STATE_NOT_INSERTED)).build())
        assertEquals("#${R.string.toll_not_inserted}", toll.text)

        val ev = mapper.evStatus(EvStatus.Builder().setEvChargePortConnected(ok(true)).build())
            .associateBy { it.key }
        assertEquals("#${R.string.yes}", ev.getValue(CarReadingMapper.Keys.EV_PORT_CONNECTED).text)
        assertFalse(ev.getValue(CarReadingMapper.Keys.EV_PORT_OPEN).available)
    }

    @Test
    fun `beschleunigung mit drei achsen`() {
        val reading = mapper.accelerometer(Accelerometer(ok(listOf(0.1f, 0.2f, 9.8f))))
        assertEquals(listOf("x", "y", "z"), reading.axisLabels)
        assertEquals("x=0,10  y=0,20  z=9,80 m/s²", ValueFormatter.format(reading, Locale.GERMANY))
    }

    @Test
    fun `platzhalter decken alle werte ab und sind nicht verfuegbar`() {
        val placeholders = mapper.placeholders(exteriorDimensionsSupported = false)
        assertEquals(23, placeholders.size)
        assertEquals(placeholders.size, placeholders.map { it.key }.toSet().size)
        assertTrue(placeholders.none { it.available })
        assertTrue(placeholders.all { it.group != null })
        // Die Fahrzeugposition steht an erster Stelle.
        assertEquals(CarReadingMapper.Keys.LOCATION, placeholders.first().key)
        // Jede Gruppe ist auf dem Fahrzeugdisplay vertreten.
        assertEquals(CarSensorGroup.entries.toSet(), placeholders.mapNotNull { it.group }.toSet())
    }

    @Test
    fun `nicht unterstuetzte aussenabmessungen`() {
        val reading = mapper.exteriorDimensions(null)
        assertFalse(reading.available)
        assertEquals(CarReadingMapper.Keys.DIMENSIONS, reading.key)
    }

    @Test
    fun `einheiten und unbekannte konstanten`() {
        assertEquals("mi", mapper.unitName(CarUnit.MILE))
        assertEquals("mph", mapper.unitName(CarUnit.MILES_PER_HOUR))
        assertEquals("#${R.string.unknown}", mapper.unitName(-1))
        assertEquals("#${R.string.unknown}", mapper.fuelTypeName(EnergyProfile.FUEL_TYPE_UNKNOWN))
    }
}
