# Auftrag: Android-App „AAutoDemo“ (Android Auto POI-App mit Sensoranzeige)

Erstelle im aktuellen Verzeichnis ein vollständiges, baubares Android-Studio-Projekt
für die App **AAutoDemo**. Arbeite die Schritte unten der Reihe nach ab. Prüfe am Ende,
dass das Projekt baut (`./gradlew assembleDebug`). Behebe dabei auftretende Fehler selbst.

## 1. Projektgrundlagen
- App-Name: `AAutoDemo`, Package/ApplicationId: `de.achalmgucker.aautodemo` (bei Bedarf anpassbar).
- Sprache: ausschließlich **Kotlin**.
- `minSdk = 33` (Android 13), `targetSdk`/`compileSdk` = aktuelle stabile API-Version.
- Projektformat für das aktuelle stabile Android Studio:
  - Gradle Kotlin DSL (`*.gradle.kts`), Version Catalog (`gradle/libs.versions.toml`),
    Gradle Wrapper und aktuelles Android Gradle Plugin.
  - Verwende aktuelle **stabile** Versionen aller Bibliotheken. Rate keine Versionsnummern,
    sondern prüfe sie, wo möglich.
- Smartphone-UI mit **Jetpack Compose** (Material 3).
- Android-Auto-Teil mit der **Android for Cars App Library**
  (`androidx.car.app:app` und `androidx.car.app:app-projected`).

## 2. Android-Auto-Integration als POI-App
- Implementiere einen `CarAppService` mit `Session` und `Screen`.
- Der Service meldet sich im Manifest mit der Kategorie
  `androidx.car.app.category.POI` an (Intent-Filter `androidx.car.app.CarAppService`).
- Lege `res/xml/automotive_app_desc.xml` mit `<uses name="template"/>` an und binde sie
  über `com.google.android.gms.car.application` ein.
- Setze die Meta-Daten `androidx.car.app.minCarApiLevel`. Die Hardware-APIs brauchen
  mindestens Car API Level 3.
- `HostValidator`: Im Debug-Build `ALLOW_ALL_HOSTS_VALIDATOR`, im Release eine
  restriktive Konfiguration (mit Kommentar).
- Verwende nur Templates, die für POI-Apps erlaubt sind (z. B. `ListTemplate` oder
  `PlaceListMapTemplate`). Beachte die Listenlimits über den `ConstraintManager`
  (`CONTENT_LIMIT_TYPE_LIST`). Bei mehr Einträgen sollen die Sensoren sinnvoll
  gruppiert oder auf Unterseiten verteilt werden.

## 3. Sensorerkennung
**a) Ohne Android-Auto-Verbindung, also auf dem Smartphone:**
- Ermittle über `SensorManager.getSensorList(Sensor.TYPE_ALL)` alle Sensoren des Geräts.
- Registriere für jeden Sensor einen `SensorEventListener` und speichere jeweils den
  letzten Messwert (alle `values[]`, mit Einheit, soweit bekannt).
- Zeige zu jedem Sensor Name, Typ (lesbarer Name), Hersteller und die aktuellen Werte.
- Registriere die Listener nur, solange die UI sichtbar ist (Lifecycle-aware), damit
  der Akku geschont wird.

**b) Mit Android-Auto-Verbindung:**
- Erkenne den Verbindungsstatus mit `androidx.car.app.connection.CarConnection`
  (`CONNECTION_TYPE_PROJECTION`).
- Ermittle über den `CarHardwareManager` (`CarInfo` und `CarSensors`) aus dem
  `CarContext` alle Daten, die Android Auto bereitstellt:
  - CarInfo: Model, EnergyProfile, Speed, Mileage, EnergyLevel, TollCard,
    EvStatus (falls verfügbar)
  - CarSensors: Accelerometer, Gyroscope, Compass, CarHardwareLocation
- Werte mit dem Status `UNAVAILABLE`, `UNKNOWN` oder `UNIMPLEMENTED` werden als
  „nicht verfügbar“ angezeigt und nicht weggelassen.
- Deklariere die nötigen Berechtigungen (z. B.
  `com.google.android.gms.permission.CAR_SPEED`, `CAR_FUEL`, `CAR_MILEAGE`,
  `ACCESS_FINE_LOCATION`) und fordere Laufzeitberechtigungen korrekt an.
- Melde alle Listener in `onDestroy` der Session bzw. des Screens wieder ab.

## 4. Anzeige und Aktualisierung
- Die angezeigten Werte werden **alle 3 Sekunden** aktualisiert. Die Sensoren liefern
  ihre Werte ereignisbasiert in einen Zwischenspeicher. Ein 3-s-Ticker (Coroutine)
  aktualisiert dann die UI.
- **Fahrzeugdisplay:** Der Screen zeigt die Android-Auto-Sensoren an und ruft alle 3 s
  `invalidate()` auf. Template-Typ und Zeilenanzahl bleiben gleich, damit es als
  Refresh zählt und nicht gegen das Step-Limit läuft.
- **Smartphone-UI:** Ohne Verbindung zeigt sie die Smartphone-Sensoren. Während einer
  Android-Auto-Verbindung zeigt sie die Android-Auto-Sensorwerte und einen
  Statushinweis „Verbunden mit Android Auto“.
- Gemeinsame Datenhaltung über ein Repository (Singleton mit `StateFlow`), das
  Car-Session und Activity im selben Prozess teilen.

## 5. Architektur und Qualität
- Saubere Paketstruktur, z. B. `car/`, `phone/`, `sensors/`, `data/`, `ui/`.
- Modell `SensorReading(name, source, type, values, unit, available, timestamp)`.
- Unit-Tests für die Formatierung und das Mapping der Sensorwerte.
- Strings in `res/values/strings.xml` (Deutsch).

## 6. Dokumentation
Erstelle eine `README.md` mit:
- Build-Anleitung
- Test mit der **Desktop Head Unit (DHU)**: Entwicklermodus in der Android-Auto-App
  aktivieren, „Unbekannte Quellen“ zulassen, Head-Unit-Server starten,
  `adb forward tcp:5277 tcp:5277`, DHU starten
- Hinweis, dass viele Fahrzeugsensoren in der DHU nur simuliert oder nicht verfügbar
  sind
- Hinweis, dass POI-Apps für eine Veröffentlichung im Play Store die
  Qualitätsrichtlinien für Android Auto erfüllen müssen

Bevor du beginnst, fasse kurz deinen Plan zusammen. Danach implementiere alles
vollständig, ohne Platzhalter oder TODOs in der Kernfunktionalität.
