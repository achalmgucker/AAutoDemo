package de.achalmgucker.aautodemo.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.TriggerEvent
import android.hardware.TriggerEventListener
import android.os.Handler
import android.os.HandlerThread
import de.achalmgucker.aautodemo.data.ReadingCache
import de.achalmgucker.aautodemo.data.SensorReading
import de.achalmgucker.aautodemo.data.SensorRepository
import de.achalmgucker.aautodemo.data.SensorSource

/**
 * Ermittelt alle Sensoren des Smartphones und schreibt deren Messwerte ereignisbasiert
 * in den [ReadingCache]. [start] und [stop] werden lifecycle-abhängig aufgerufen
 * (nur solange die UI sichtbar ist).
 */
class PhoneSensorCollector(
    context: Context,
    private val cache: ReadingCache = SensorRepository.phoneCache,
) {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(SensorManager::class.java)

    private val location = PhoneLocationSource(appContext, cache)

    private var thread: HandlerThread? = null
    private val keys = HashMap<Sensor, String>()
    private val triggerListeners = HashMap<Sensor, TriggerEventListener>()

    private val eventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            publish(event.sensor, event.values)
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }

    /** Alle Sensoren des Geräts. */
    fun discover(): List<Sensor> = sensorManager?.getSensorList(Sensor.TYPE_ALL).orEmpty()

    @Synchronized
    fun start() {
        if (thread != null || sensorManager == null) return
        val handlerThread = HandlerThread("PhoneSensors").also { it.start() }
        thread = handlerThread
        val handler = Handler(handlerThread.looper)

        val sensors = discover()
        keys.clear()
        // Erst Platzhalter anlegen, damit Liste und Reihenfolge feststehen.
        // Die GPS-Position steht an erster Stelle.
        val readings = sensors.mapIndexed { index, sensor ->
            val key = "phone-$index-${sensor.type}"
            keys[sensor] = key
            initialReading(key, sensor)
        }
        cache.replaceAll(listOf(location.placeholder()) + readings)
        location.start()

        sensors.forEach { sensor ->
            val registered = runCatching {
                if (sensor.reportingMode == Sensor.REPORTING_MODE_ONE_SHOT) {
                    requestTrigger(sensor)
                } else {
                    sensorManager.registerListener(
                        eventListener, sensor, SensorManager.SENSOR_DELAY_NORMAL, handler,
                    )
                }
            }.getOrDefault(false)
            if (!registered) {
                // z. B. fehlende Berechtigung (Schrittzähler, Herzfrequenz)
                keys[sensor]?.let { key -> cache.update(key) { it.copy(available = false) } }
            }
        }
    }

    @Synchronized
    fun stop() {
        val handlerThread = thread ?: return
        location.stop()
        sensorManager?.unregisterListener(eventListener)
        triggerListeners.forEach { (sensor, listener) ->
            sensorManager?.cancelTriggerSensor(listener, sensor)
        }
        triggerListeners.clear()
        handlerThread.quitSafely()
        thread = null
    }

    /** One-Shot-Sensoren (z. B. „erhebliche Bewegung“) melden sich nur einmal und werden neu angefordert. */
    private fun requestTrigger(sensor: Sensor): Boolean {
        val listener = triggerListeners.getOrPut(sensor) {
            object : TriggerEventListener() {
                override fun onTrigger(event: TriggerEvent) {
                    publish(event.sensor, event.values)
                    synchronized(this@PhoneSensorCollector) {
                        if (thread != null) sensorManager?.requestTriggerSensor(this, sensor)
                    }
                }
            }
        }
        return sensorManager?.requestTriggerSensor(listener, sensor) == true
    }

    private fun publish(sensor: Sensor, values: FloatArray) {
        val key = keys[sensor] ?: return
        val copy = values.toList()
        val now = System.currentTimeMillis()
        cache.update(key) { it.copy(values = copy, timestamp = now, available = true) }
    }

    private fun initialReading(key: String, sensor: Sensor): SensorReading {
        val info = PhoneSensorTypes.info(sensor.type)
        val typeName = info?.let { appContext.getString(it.nameRes) } ?: sensor.stringType
        return SensorReading(
            key = key,
            name = sensor.name,
            source = SensorSource.PHONE,
            type = typeName,
            unit = info?.unit,
            available = true,
            axisLabels = info?.axisLabels,
            vendor = sensor.vendor,
            decimals = info?.decimals ?: 2,
        )
    }
}
