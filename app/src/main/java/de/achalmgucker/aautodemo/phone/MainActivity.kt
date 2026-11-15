package de.achalmgucker.aautodemo.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.achalmgucker.aautodemo.data.SensorRepository
import de.achalmgucker.aautodemo.data.isProjectionConnected
import de.achalmgucker.aautodemo.sensors.PhoneSensorCollector
import de.achalmgucker.aautodemo.ui.theme.AAutoDemoTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var phoneSensors: PhoneSensorCollector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        phoneSensors = PhoneSensorCollector(this)

        // Smartphone-Sensoren nur erfassen, solange die UI sichtbar ist und keine
        // Android-Auto-Verbindung besteht (dann werden die Fahrzeugwerte angezeigt).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                SensorRepository.connectionType
                    .map(::isProjectionConnected)
                    .distinctUntilChanged()
                    .collectLatest { connected ->
                        if (!connected) {
                            phoneSensors.start()
                            try {
                                awaitCancellation()
                            } finally {
                                phoneSensors.stop()
                            }
                        }
                    }
            }
        }

        setContent {
            AAutoDemoTheme {
                MainScreen(onPermissionsChanged = ::restartPhoneSensors)
            }
        }
    }

    /** Nach neu erteilten Berechtigungen (z. B. Schrittzähler) die Listener neu registrieren. */
    private fun restartPhoneSensors() {
        val visible = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (visible && !isProjectionConnected(SensorRepository.connectionType.value)) {
            phoneSensors.stop()
            phoneSensors.start()
        }
    }
}
