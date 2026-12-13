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
Berechtigungen `androidx.car.app.NAVIGATION_TEMPLATES` und `androidx.car.app.ACCESS_SURFACE`; die
zweite verlangt die Play Console, die App zeichnet selbst keine Karte).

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
   Play Store installierte Apps nicht an. Für die DHU reicht das aus, für ein echtes Fahrzeug
   nicht (siehe [Test im Fahrzeug](#test-im-fahrzeug)).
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

## Test im Fahrzeug

**„Unbekannte Quellen“ reicht im echten Fahrzeug nicht aus.** Beim Verbinden fragt Android Auto den
Play Store, ob ein Konto auf dem Smartphone die App dort bezogen hat. Ist das nicht der Fall
(Installation per ADB oder Android Studio), fehlt AAutoDemo im Launcher des Fahrzeugs. Beobachtet
am 13.12.2026 mit einem Audi und Android Auto 18.3:

```
Finsky:        PlayGearheadService de.achalmgucker.aautodemo, app owners empty
CAR.VALIDATOR: Package DENIED; failed all other checks [de.achalmgucker.aautodemo]
```

Direkt nach einem DHU-Test kann die App im Fahrzeug trotzdem einmal erscheinen, vermutlich weil
Android Auto die zuletzt benutzte Navigations-App wiederherstellt. Nach einem App-Wechsel oder bei
der nächsten Verbindung ist sie wieder weg.

Meldungen prüfen (Smartphone nach der Fahrt ohne Neustart anschließen):

```bash
adb logcat -d | grep -E "CAR.VALIDATOR|PlayGearheadService"
```

Der Logpuffer ist klein. Vor der Fahrt `adb logcat -G 16M` ausführen (gilt bis zum Neustart).

### Installation über den internen Test

Damit der Play Store das Konto als Besitzer der App kennt, wird sie über den internen Test der
Play Console installiert. Im Fahrzeug ist dieser Weg noch nicht erprobt.

1. `versionCode` in `app/build.gradle.kts` bei jedem weiteren Upload erhöhen.
2. In Android Studio *Build → Generate Signed App Bundle or APK → Android App Bundle* wählen und
   mit dem eigenen Schlüssel die Variante *release* bauen.
3. In der Play Console die App anlegen und unter *Erweiterte Einstellungen → Formfaktoren*
   Android Auto hinzufügen.
4. Das Bundle (`.aab`) unter *Interner Test* hochladen und das Google-Konto des Smartphones als
   Tester eintragen.
5. Die Debug-Version deinstallieren (andere Signatur), dann die App über den Testlink aus dem
   Play Store installieren.
6. Die Berechtigungen in der App neu erteilen und das Smartphone mit dem Fahrzeug verbinden.

`./gradlew bundleRelease` baut nur ein unsigniertes Bundle
(`app/build/outputs/bundle/release/app-release.aab`). Es eignet sich zur Kontrolle, nicht zum Upload.

## Veröffentlichung

Debug-Builds akzeptieren jeden Host (`HostValidator.ALLOW_ALL_HOSTS_VALIDATOR`).
Release-Builds akzeptieren nur die Hosts aus `res/values/hosts_allowlist.xml`.

Für eine öffentliche Veröffentlichung im Play Store müssen Auto-Apps die
[Qualitätsrichtlinien für Android-Apps im Auto](https://developer.android.com/docs/quality-guidelines/car-app-quality)
erfüllen. Google prüft das beim Review. AAutoDemo meldet sich als Navigations-App an, bietet aber
keine Navigation. Eine reine Sensoranzeige würde deshalb vermutlich abgelehnt. Die App eignet sich
daher nur für Entwicklung und Test, im Fahrzeug über den internen Test.
