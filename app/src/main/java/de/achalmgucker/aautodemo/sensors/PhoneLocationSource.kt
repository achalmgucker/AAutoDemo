package de.achalmgucker.aautodemo.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.util.Log
import androidx.core.content.ContextCompat
import de.achalmgucker.aautodemo.R
import de.achalmgucker.aautodemo.data.ReadingCache
import de.achalmgucker.aautodemo.data.SensorReading
import de.achalmgucker.aautodemo.data.SensorRepository
import de.achalmgucker.aautodemo.data.SensorSource
import de.achalmgucker.aautodemo.ui.ValueFormatter

/**
 * GPS-Position des Smartphones über den [LocationManager] (ohne Google Play Services).
 *
 * Bevorzugt wird der Fused Provider (GPS + WLAN/Mobilfunk), ersatzweise GPS bzw. Netzwerk.
 * Die Position wird als eigener Eintrag [KEY] im [ReadingCache] geführt. Ohne
 * Standortberechtigung oder bei deaktivierter Ortung ist er „nicht verfügbar“.
 */
class PhoneLocationSource(
    context: Context,
    private val cache: ReadingCache = SensorRepository.phoneCache,
) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(LocationManager::class.java)
    private val executor = ContextCompat.getMainExecutor(appContext)
    private var activeProvider: String? = null

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = publish(location)

        override fun onProviderEnabled(provider: String) {
            cache.update(KEY) { it.copy(available = true) }
        }

        override fun onProviderDisabled(provider: String) {
            cache.update(KEY) { it.copy(available = false, text = null, timestamp = 0L) }
        }
    }

    /** Bester verfügbarer Provider oder `null`, wenn das Gerät keine Ortung bietet. */
    private fun bestProvider(): String? = locationManager?.let { lm ->
        PREFERRED_PROVIDERS.firstOrNull { lm.hasProvider(it) }
    }

    private fun hasPermission(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
            ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED
        }

    /** Platzhalter für die Liste (vor dem ersten Positions-Fix). */
    fun placeholder(): SensorReading {
        val provider = bestProvider()
        val available = provider != null && hasPermission() &&
            locationManager?.isProviderEnabled(provider) == true
        return SensorReading(
            key = KEY,
            name = appContext.getString(R.string.phone_location),
            source = SensorSource.PHONE,
            type = appContext.getString(R.string.location_type, provider ?: "–"),
            available = available,
        )
    }

    /** Startet die Positionsupdates im Intervall der Anzeigeaktualisierung. */
    fun start() {
        val lm = locationManager ?: return
        val provider = bestProvider() ?: return
        if (activeProvider != null) return
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            cache.update(KEY) { it.copy(available = false) }
            return
        }
        try {
            lm.getLastKnownLocation(provider)?.let(::publish)
            val request = LocationRequest.Builder(SensorRepository.UPDATE_INTERVAL_MS)
                .setQuality(LocationRequest.QUALITY_HIGH_ACCURACY)
                .build()
            lm.requestLocationUpdates(provider, request, executor, listener)
            activeProvider = provider
        } catch (e: SecurityException) {
            Log.w(TAG, "Standortupdates nicht erlaubt", e)
            cache.update(KEY) { it.copy(available = false) }
        }
    }

    fun stop() {
        if (activeProvider == null) return
        locationManager?.removeUpdates(listener)
        activeProvider = null
    }

    private fun publish(location: Location) {
        val text = ValueFormatter.formatCoordinates(
            location.latitude,
            location.longitude,
            if (location.hasAccuracy()) location.accuracy else null,
        )
        cache.update(KEY) {
            it.copy(text = text, available = true, timestamp = location.time.takeIf { t -> t > 0 }
                ?: System.currentTimeMillis())
        }
    }

    companion object {
        const val KEY = "phone-location"
        private const val TAG = "PhoneLocationSource"
        private val PREFERRED_PROVIDERS = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
    }
}
