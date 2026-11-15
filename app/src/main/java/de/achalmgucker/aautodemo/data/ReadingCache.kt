package de.achalmgucker.aautodemo.data

/**
 * Thread-sicherer Zwischenspeicher für die zuletzt gemeldeten Werte.
 *
 * Sensoren schreiben ereignisbasiert hinein (von beliebigen Threads), die UI liest in festen
 * Intervallen einen [snapshot]. Die Einfügereihenfolge bleibt erhalten, damit Listen stabil
 * bleiben (z. B. die Zeilenanzahl auf dem Fahrzeugdisplay).
 */
class ReadingCache {
    private val lock = Any()
    private val readings = LinkedHashMap<String, SensorReading>()

    /** Ersetzt den gesamten Inhalt (z. B. durch Platzhalter beim Start). */
    fun replaceAll(newReadings: List<SensorReading>) = synchronized(lock) {
        readings.clear()
        newReadings.forEach { readings[it.key] = it }
    }

    /** Fügt Werte ein bzw. ersetzt sie an ihrer bisherigen Position. */
    fun putAll(newReadings: List<SensorReading>) = synchronized(lock) {
        newReadings.forEach { readings[it.key] = it }
    }

    /** Aktualisiert einen vorhandenen Wert; unbekannte Schlüssel werden ignoriert. */
    fun update(key: String, transform: (SensorReading) -> SensorReading) = synchronized(lock) {
        readings[key]?.let { readings[key] = transform(it) }
    }

    fun clear() = synchronized(lock) { readings.clear() }

    fun snapshot(): List<SensorReading> = synchronized(lock) { readings.values.toList() }
}
