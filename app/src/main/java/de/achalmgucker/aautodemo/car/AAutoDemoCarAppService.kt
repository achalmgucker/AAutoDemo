package de.achalmgucker.aautodemo.car

import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import de.achalmgucker.aautodemo.BuildConfig
import de.achalmgucker.aautodemo.R

/** Einstiegspunkt für Android Auto (Kategorie POI, siehe AndroidManifest.xml). */
class AAutoDemoCarAppService : CarAppService() {

    override fun createHostValidator(): HostValidator =
        if (BuildConfig.DEBUG) {
            // Debug: jeder Host darf sich verbinden (z. B. Desktop Head Unit, Emulatoren).
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            // Release: nur bekannte, signaturgeprüfte Hosts (Android Auto, Android Automotive OS).
            // res/values/hosts_allowlist.xml enthält Signatur-Digest und Paketnamen der
            // offiziellen Google-Hosts; weitere Hosts dort oder per addAllowedHost() ergänzen.
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(R.array.hosts_allowlist)
                .build()
        }

    override fun onCreateSession(): Session = SensorSession()
}
