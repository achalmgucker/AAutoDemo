package de.achalmgucker.aautodemo.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import de.achalmgucker.aautodemo.data.SensorRepository

/**
 * Android-Auto-Session: startet die Fahrzeugdatenerfassung und meldet in [onDestroy]
 * alle Listener wieder ab.
 */
class SensorSession : Session() {

    private var collector: CarSensorCollector? = null

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                collector?.stop()
                collector = null
                SensorRepository.setCarSessionActive(false)
                SensorRepository.carCache.clear()
            }
        })
    }

    override fun onCreateScreen(intent: Intent): Screen {
        val newCollector = CarSensorCollector(carContext, CarReadingMapper(carContext::getString))
        collector = newCollector
        newCollector.start()
        SensorRepository.setCarSessionActive(true)
        return SensorGroupListScreen(carContext, newCollector)
    }
}
