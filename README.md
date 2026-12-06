# AAutoDemo

Android-App (Kotlin, minSdk 33 / Android 13), die alle verfügbaren Sensoren ermittelt und
ihre aktuellen Werte alle 3 Sekunden anzeigt:

- **GPS-Position:** steht immer an erster Stelle der Liste. Ohne Android Auto ist es die Position
  des Smartphones (`LocationManager`, bevorzugt Fused Provider, sonst GPS bzw. Netzwerk). Mit Android
  Auto ist es die Fahrzeugposition (`CarSensors` → `CarHardwareLocation`). Format:
  `52,51627° N, 13,37770° O (±5 m)`.
- **Ohne Android Auto:** alle Sensoren des Smartphones (`SensorManager.getSensorList(Sensor.TYPE_ALL)`).
- **Mit Android Auto:** alle Fahrzeugdaten, die Android Auto über den `CarHardwareManager`
  bereitstellt (`CarInfo`: Modell, Energieprofil, Außenabmessungen, Geschwindigkeit, Kilometerstand,
  Energiestand, Mautkarte, EV-Status; `CarSensors`: Beschleunigung, Gyroskop, Kompass, Standort).
  Die Werte erscheinen auf dem Fahrzeugdisplay und in der Smartphone-App.

Gegenüber Android Auto meldet sich die App als **Navigations-App** (`androidx.car.app.category.NAVIGATION`,
Berechtigung `androidx.car.app.NAVIGATION_TEMPLATES`).

## Technik

| Bereich        | Version / Bibliothek                                     |
|----------------|----------------------------------------------------------|
| Build          | Gradle 9.9.1 (Wrapper), AGP 9.5.1 (integriertes Kotlin), Version Catalog |
| Sprache        | Kotlin 2.4.21                                            |
| SDK            | minSdk 33, compile-/targetSdk 37                         |
| Smartphone-UI  | Jetpack Compose (BOM 2026.09.00), Material 3              |
| Android Auto   | `androidx.car.app:app` + `app-projected` 1.7.0, min. Car API Level 3 |

### Paketstruktur (`de.achalmgucker.aautodemo`)

```
AAutoDemoApp.kt         Application, beobachtet CarConnection
data/                   SensorReading (Modell), ReadingCache, SensorRepository (StateFlows, 3-s-Ticker)
sensors/                PhoneSensorCollector, PhoneSensorTypes (Typnamen, Einheiten, Achsen)
car/                    CarAppService, Session, Screens, CarSensorCollector, CarReadingMapper, Paging
phone/                  MainActivity, MainScreen (Compose)
ui/                     ValueFormatter, Theme
```

### Datenfluss

1. Die Sensoren melden ihre Werte ereignisbasiert in einen `ReadingCache`. Für das Smartphone
   übernimmt das `PhoneSensorCollector`, für das Fahrzeug `CarSensorCollector`.
2. `SensorRepository.phoneReadings` und `carReadings` sind `StateFlow`s. Ein Ticker liest
   alle 3 s einen Schnappschuss des Caches. Er läuft nur, solange jemand die Flows beobachtet.
3. Die Compose-UI und die Car-Screens beobachten diese Flows. Die Car-Screens rufen bei
   Änderungen `invalidate()` auf. Template-Typ und Zeilenanzahl bleiben dabei gleich, damit der
   Host das als Refresh wertet und es nicht aufs Step-Limit angerechnet wird.

Smartphone-Sensoren werden nur registriert, solange die Activity sichtbar ist und keine
Android-Auto-Verbindung besteht. Die Fahrzeug-Listener werden beim Start der Session registriert
und in `onDestroy` der Session wieder abgemeldet.

Auf dem Fahrzeugdisplay sind die Werte in Gruppen aufgeteilt (Fahrzeug, Energie, Fahrt, Elektro,
Bewegungssensoren, Standort). Überschreitet eine Gruppe das Listenlimit des Hosts
(`ConstraintManager.CONTENT_LIMIT_TYPE_LIST`), führt die letzte Zeile zur nächsten Seite.

Werte, die Android Auto mit dem Status `UNKNOWN`, `UNAVAILABLE` oder `UNIMPLEMENTED` meldet,
werden als „nicht verfügbar“ angezeigt und nicht weggelassen.

## Build

Voraussetzungen: aktuelles Android Studio (bzw. JDK 17 oder neuer), Android SDK Platform 37.

```bash
./gradlew assembleDebug          # Debug-APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # Unit-Tests (Formatierung, Mapping, Paging, Cache)
./gradlew installDebug           # Auf verbundenes Gerät installieren
```

Unter Windows `gradlew.bat` statt `./gradlew` verwenden. Alternativ das Projekt einfach in
Android Studio öffnen und ausführen.

### Berechtigungen

- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`: GPS-Position des Smartphones und
  Fahrzeugposition (`CarHardwareLocation`).
  Kann in der App oder auf dem Fahrzeugdisplay über „Standort erlauben“ angefordert werden.
  Der Dialog erscheint auf dem Smartphone.
- `ACTIVITY_RECOGNITION`: Schrittzähler und Schritterkennung des Smartphones.
- `com.google.android.gms.permission.CAR_SPEED`, `CAR_FUEL`, `CAR_MILEAGE`: Fahrzeugdaten.
  Sie sind im Manifest deklariert und werden vom Android-Auto-Host geprüft.

Sensoren, für die eine Berechtigung fehlt (z. B. Herzfrequenz), erscheinen als „nicht verfügbar“.

## Test mit der Desktop Head Unit (DHU)

1. **DHU installieren:** Android Studio → *SDK Manager* → *SDK Tools* → „Android Auto Desktop
   Head Unit Emulator“. Die DHU liegt danach unter `<SDK>/extras/google/auto/`.
2. **Entwicklermodus in der Android-Auto-App aktivieren:** Auf dem Smartphone
   *Einstellungen → Verbundene Geräte → Verbindungseinstellungen → Android Auto* öffnen
   (bzw. die Android-Auto-App). Dort ganz unten zehnmal auf *Version* tippen und den Dialog bestätigen.
3. **Unbekannte Quellen zulassen:** Im Überlaufmenü (⋮) *Entwicklereinstellungen* öffnen und
   *Unbekannte Quellen* aktivieren. Ohne diese Einstellung zeigt Android Auto nicht über den
   Play Store installierte Apps nicht an.
4. **Head-Unit-Server starten:** Im Überlaufmenü (⋮) der Android-Auto-Einstellungen
   *Server für Infotainmentsystem starten* wählen.
5. **Port weiterleiten** (Smartphone per USB verbunden, USB-Debugging an):
   ```bash
   adb forward tcp:5277 tcp:5277
   ```
6. **DHU starten:**
   ```bash
   cd <SDK>/extras/google/auto
   ./desktop-head-unit          # Windows: desktop-head-unit.exe
   ```
7. App installieren (`./gradlew installDebug`) und im App-Launcher der DHU **AAutoDemo** öffnen.
   Die Smartphone-App zeigt danach „Verbunden mit Android Auto“ und die Fahrzeugwerte.

> **Hinweis:** Die DHU simuliert viele Fahrzeugsensoren nur teilweise oder gar nicht.
> Geschwindigkeit, Kilometerstand und Energiestand liefern oft feste Testwerte. Beschleunigung,
> Gyroskop, Kompass, Mautkarte oder EV-Status sind häufig „nicht verfügbar“. Einige Werte lassen
> sich über die DHU-Konsole oder Startparameter beeinflussen (siehe `desktop-head-unit --help`).
> Verlässliche Werte gibt es nur in einem echten Fahrzeug. Auch dort hängt der Umfang von
> Fahrzeug und Android-Auto-Version ab.

## Veröffentlichung

Debug-Builds akzeptieren jeden Host (`HostValidator.ALLOW_ALL_HOSTS_VALIDATOR`).
Release-Builds akzeptieren nur die Hosts aus `res/values/hosts_allowlist.xml`.

POI-Apps müssen für eine Veröffentlichung im Play Store die
[Qualitätsrichtlinien für Android-Apps im Auto](https://developer.android.com/docs/quality-guidelines/car-app-quality)
erfüllen. Google prüft das beim Review. Insbesondere muss eine POI-App tatsächlich Orte
(Points of Interest) anbieten. Eine reine Sensoranzeige wie diese Demo würde vermutlich
abgelehnt. Sie eignet sich daher nur für Entwicklung und Test, etwa über interne Test-Tracks
mit „Unbekannte Quellen“.
