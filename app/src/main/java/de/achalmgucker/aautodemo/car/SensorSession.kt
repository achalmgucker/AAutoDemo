package de.achalmgucker.aautodemo.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.achalmgucker.aautodemo.data.SensorRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Android-Auto-Session: startet die Fahrzeugdatenerfassung und meldet in [onDestroy]
 * alle Listener wieder ab.
 *
 * Solange die Session sichtbar ist, wird alle 3 s geprüft, ob Berechtigungen erteilt oder
 * entzogen wurden (z. B. in der Smartphone-App); dann meldet der Collector sich neu an.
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
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    collector?.refreshPermissions()
                    delay(PERMISSION_CHECK_INTERVAL_MS)
                }
            }
        }
    }

    override fun onCreateScreen(intent: Intent): Screen {
        val newCollector = CarSensorCollector(carContext, CarReadingMapper(carContext::getString))
        collector = newCollector
        newCollector.start()
        SensorRepository.setCarSessionActive(true)
        return SensorGroupListScreen(carContext, newCollector)
    }

    private companion object {
        const val PERMISSION_CHECK_INTERVAL_MS = 3_000L
    }
}
