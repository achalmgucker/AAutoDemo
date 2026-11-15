package de.achalmgucker.aautodemo.data

import androidx.car.app.connection.CarConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/**
 * Gemeinsame Datenhaltung für Smartphone-UI und Android-Auto-Session (gleicher Prozess).
 *
 * Die Sensoren schreiben ereignisbasiert in [phoneCache] bzw. [carCache]. [phoneReadings] und
 * [carReadings] veröffentlichen alle [UPDATE_INTERVAL_MS] einen Schnappschuss. Der Ticker läuft
 * nur, solange jemand die Flows beobachtet.
 */
object SensorRepository {

    const val UPDATE_INTERVAL_MS = 3_000L
    private const val STOP_TIMEOUT_MS = 1_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val phoneCache = ReadingCache()
    val carCache = ReadingCache()

    private val _connectionType = MutableStateFlow(CarConnection.CONNECTION_TYPE_NOT_CONNECTED)

    /** Verbindungsart laut [CarConnection]. */
    val connectionType: StateFlow<Int> = _connectionType.asStateFlow()

    private val _carSessionActive = MutableStateFlow(false)

    /** `true`, solange die App auf dem Fahrzeugdisplay läuft und Fahrzeugdaten sammelt. */
    val carSessionActive: StateFlow<Boolean> = _carSessionActive.asStateFlow()

    val phoneReadings: StateFlow<List<SensorReading>> = ticker(phoneCache)
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val carReadings: StateFlow<List<SensorReading>> = ticker(carCache)
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun setConnectionType(type: Int) {
        _connectionType.value = type
    }

    fun setCarSessionActive(active: Boolean) {
        _carSessionActive.value = active
    }

    /** Liefert sofort und danach alle [intervalMs] einen Schnappschuss des Caches. */
    fun ticker(cache: ReadingCache, intervalMs: Long = UPDATE_INTERVAL_MS): Flow<List<SensorReading>> =
        flow {
            while (true) {
                emit(cache.snapshot())
                delay(intervalMs)
            }
        }
}

/** Android Auto projiziert auf das Fahrzeugdisplay. */
fun isProjectionConnected(connectionType: Int): Boolean =
    connectionType == CarConnection.CONNECTION_TYPE_PROJECTION
