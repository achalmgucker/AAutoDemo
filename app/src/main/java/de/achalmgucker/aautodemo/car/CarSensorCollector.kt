package de.achalmgucker.aautodemo.car

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.annotation.OptIn
import androidx.car.app.CarContext
import androidx.car.app.annotations.ExperimentalCarApi
import androidx.car.app.hardware.CarHardwareManager
import androidx.car.app.hardware.common.OnCarDataAvailableListener
import androidx.car.app.hardware.info.Accelerometer
import androidx.car.app.hardware.info.CarHardwareLocation
import androidx.car.app.hardware.info.CarInfo
import androidx.car.app.hardware.info.CarSensors
import androidx.car.app.hardware.info.Compass
import androidx.car.app.hardware.info.EnergyLevel
import androidx.car.app.hardware.info.EvStatus
import androidx.car.app.hardware.info.Gyroscope
import androidx.car.app.hardware.info.Mileage
import androidx.car.app.hardware.info.Speed
import androidx.car.app.hardware.info.TollCard
import androidx.core.content.ContextCompat
import de.achalmgucker.aautodemo.data.ReadingCache
import de.achalmgucker.aautodemo.data.SensorReading
import de.achalmgucker.aautodemo.data.SensorRepository

/**
 * Sammelt alle Daten, die Android Auto über den [CarHardwareManager] bereitstellt
 * (CarInfo und CarSensors), und schreibt sie ereignisbasiert in den [ReadingCache].
 *
 * Nicht unterstützte APIs oder fehlende Berechtigungen führen nicht zum Absturz: Die
 * betroffenen Werte bleiben als „nicht verfügbar“ in der Liste.
 */
@OptIn(ExperimentalCarApi::class)
class CarSensorCollector(
    private val carContext: CarContext,
    private val mapper: CarReadingMapper,
    private val cache: ReadingCache = SensorRepository.carCache,
) {
    private val executor = ContextCompat.getMainExecutor(carContext)
    private val carInfo: CarInfo
    private val carSensors: CarSensors

    init {
        val hardware = carContext.getCarService(CarHardwareManager::class.java)
        carInfo = hardware.carInfo
        carSensors = hardware.carSensors
    }

    private val exteriorDimensionsSupported get() = carContext.carAppApiLevel >= 7

    private var started = false
    private var locationRegistered = false

    /** Berechtigungen, die beim letzten [start] erteilt waren. */
    private var grantedAtStart: Set<String> = emptySet()

    private val tollListener = OnCarDataAvailableListener<TollCard> { publish(mapper.tollCard(it)) }
    private val energyLevelListener =
        OnCarDataAvailableListener<EnergyLevel> { publish(mapper.energyLevel(it)) }
    private val speedListener = OnCarDataAvailableListener<Speed> { publish(mapper.speed(it)) }
    private val mileageListener = OnCarDataAvailableListener<Mileage> { publish(mapper.mileage(it)) }
    private val evStatusListener = OnCarDataAvailableListener<EvStatus> { publish(mapper.evStatus(it)) }
    private val accelerometerListener =
        OnCarDataAvailableListener<Accelerometer> { publish(mapper.accelerometer(it)) }
    private val gyroscopeListener =
        OnCarDataAvailableListener<Gyroscope> { publish(mapper.gyroscope(it)) }
    private val compassListener = OnCarDataAvailableListener<Compass> { publish(mapper.compass(it)) }
    private val locationListener =
        OnCarDataAvailableListener<CarHardwareLocation> { publish(mapper.location(it)) }

    fun hasLocationPermission(): Boolean = isGranted(Manifest.permission.ACCESS_FINE_LOCATION)

    /** Laufzeitberechtigungen aus [RUNTIME_PERMISSIONS], die noch fehlen. */
    fun missingPermissions(): List<String> = RUNTIME_PERMISSIONS.filterNot(::isGranted)

    /**
     * Meldet alle Listener neu an, wenn sich seit [start] Berechtigungen geändert haben.
     * Der Host prüft die Berechtigung beim Anmelden; ein vorher abgelehnter Listener
     * liefert sonst nie Werte, auch wenn die Berechtigung später erteilt wird.
     */
    fun refreshPermissions() {
        if (!started) return
        if (RUNTIME_PERMISSIONS.filter(::isGranted).toSet() != grantedAtStart) {
            stop()
            start()
        }
    }

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(carContext, permission) == PackageManager.PERMISSION_GRANTED

    fun start() {
        if (started) return
        started = true
        grantedAtStart = RUNTIME_PERMISSIONS.filter(::isGranted).toSet()
        cache.replaceAll(mapper.placeholders(exteriorDimensionsSupported))

        // Einmalige Abfragen
        safely("fetchModel") { carInfo.fetchModel(executor) { publish(mapper.model(it)) } }
        safely("fetchEnergyProfile") {
            carInfo.fetchEnergyProfile(executor) { publish(mapper.energyProfile(it)) }
        }
        if (exteriorDimensionsSupported) {
            safely("fetchExteriorDimensions") {
                carInfo.fetchExteriorDimensions(executor) { publish(mapper.exteriorDimensions(it)) }
            }
        }

        // Fortlaufende Werte
        safely("addTollListener") { carInfo.addTollListener(executor, tollListener) }
        safely("addEnergyLevelListener") { carInfo.addEnergyLevelListener(executor, energyLevelListener) }
        safely("addSpeedListener") { carInfo.addSpeedListener(executor, speedListener) }
        safely("addMileageListener") { carInfo.addMileageListener(executor, mileageListener) }
        safely("addEvStatusListener") { carInfo.addEvStatusListener(executor, evStatusListener) }

        val rate = CarSensors.UPDATE_RATE_NORMAL
        safely("addAccelerometerListener") {
            carSensors.addAccelerometerListener(rate, executor, accelerometerListener)
        }
        safely("addGyroscopeListener") { carSensors.addGyroscopeListener(rate, executor, gyroscopeListener) }
        safely("addCompassListener") { carSensors.addCompassListener(rate, executor, compassListener) }
        startLocation()
    }

    /** Standort-Listener registrieren, sofern die Standortberechtigung erteilt ist. */
    private fun startLocation() {
        if (!started || locationRegistered) return
        if (!hasLocationPermission()) {
            publish(mapper.locationUnavailable())
            return
        }
        locationRegistered = safely("addCarHardwareLocationListener") {
            carSensors.addCarHardwareLocationListener(CarSensors.UPDATE_RATE_NORMAL, executor, locationListener)
        }
    }

    fun stop() {
        if (!started) return
        started = false
        safely("removeTollListener") { carInfo.removeTollListener(tollListener) }
        safely("removeEnergyLevelListener") { carInfo.removeEnergyLevelListener(energyLevelListener) }
        safely("removeSpeedListener") { carInfo.removeSpeedListener(speedListener) }
        safely("removeMileageListener") { carInfo.removeMileageListener(mileageListener) }
        safely("removeEvStatusListener") { carInfo.removeEvStatusListener(evStatusListener) }
        safely("removeAccelerometerListener") { carSensors.removeAccelerometerListener(accelerometerListener) }
        safely("removeGyroscopeListener") { carSensors.removeGyroscopeListener(gyroscopeListener) }
        safely("removeCompassListener") { carSensors.removeCompassListener(compassListener) }
        if (locationRegistered) {
            safely("removeCarHardwareLocationListener") {
                carSensors.removeCarHardwareLocationListener(locationListener)
            }
            locationRegistered = false
        }
    }

    private fun publish(readings: List<SensorReading>) {
        if (started) cache.putAll(readings)
    }

    private fun publish(reading: SensorReading) = publish(listOf(reading))

    /** Führt einen Host-Aufruf aus; Fehler (z. B. SecurityException, nicht unterstützt) werden geloggt. */
    private inline fun safely(what: String, block: () -> Unit): Boolean =
        try {
            block()
            true
        } catch (e: Exception) {
            Log.w(TAG, "$what fehlgeschlagen", e)
            false
        }

    companion object {
        private const val TAG = "CarSensorCollector"

        /**
         * Laufzeitberechtigungen für die Fahrzeugdaten. CAR_SPEED, CAR_MILEAGE und CAR_FUEL
         * sind „dangerous“: Ohne Anfrage lehnt der Android-Auto-Host die Listener ab.
         */
        val RUNTIME_PERMISSIONS = listOf(
            "com.google.android.gms.permission.CAR_SPEED",
            "com.google.android.gms.permission.CAR_MILEAGE",
            "com.google.android.gms.permission.CAR_FUEL",
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
}
