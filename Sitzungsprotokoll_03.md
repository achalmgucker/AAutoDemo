# Sitzungsprotokoll 03 – Projekt AAutoDemo

| | |
|---|---|
| **Datum** | 15.11.2026 |
| **Projektverzeichnis** | `%USERPROFILE%\AndroidStudioProjects\AAutoDemo` |
| **Werkzeug** | Claude Code (VS Code), Modell Claude Opus 5.5 |
| **Stand** | Aktualisierte Fassung von [Sitzungsprotokoll_02.md](Sitzungsprotokoll_02.md). Neu ist die Klärung, ob sich ein anderer Android-Auto-App-Typ für eine Veröffentlichung im Play Store eignet. Alle Benutzerangaben stehen im Wortlaut darin. |
| **Ergebnis** | Baubares Android-Studio-Projekt. Build, 32 Unit-Tests und Lint ohne Fehler. |

---

## 1. Übersicht der Arbeitsschritte

| Nr. | Benutzerangabe (Kurzform) | Ergebnis |
|---|---|---|
| 1 | Prompt für Claude Code aus den Vorarbeiten erstellen | Prompt formuliert, vom Benutzer als [Auftrag.md](Auftrag.md) gespeichert |
| 2 | Auftrag aus `Auftrag.md` ausführen | Vollständiges Projekt erstellt, gebaut, getestet |
| 3 | Sitzungsprotokoll erstellen | [Sitzungsprotokoll_01.md](Sitzungsprotokoll_01.md) |
| 4 | GPS-Koordinaten mit ausgeben, bei Android Auto die Fahrzeugposition | Smartphone-Position ergänzt, Fahrzeugposition nach oben verschoben |
| 5 | Aktualisiertes Protokoll mit den Benutzerangaben | [Sitzungsprotokoll_02.md](Sitzungsprotokoll_02.md) |
| 6 | Gibt es einen anderen, im Play Store zulässigen App-Typ mit dem Funktionsumfang von AAutoDemo? | Nein. POI- oder Wetter-App mit Fahrzeugdaten als Zusatz wären möglich |
| 7 | Protokoll inkl. Benutzerangaben aktualisieren | dieses Dokument |

---

## 2. Schritt 1 – Prompt erstellen

### 2.1 Angabe des Benutzers

Der Benutzer hat den Inhalt von [Vorarbeiten.md](Vorarbeiten.md) eingefügt:

> Bitte erstelle mir einen Prompt, mit dem ich Claude Code bauftragen kann, mir eine Android App mit folgenden Eigenschaften zu erstellen:
>
> ## Grundlegende Eigenschaften des Projekts
>
> - Android App lauffähig auf Geräten mit Android 13 oder höher.
> - Projektformat für das aktuelle Android Studio verwenden.
> - Bevorzugte Programmiersprache ist Kotlin.
> - Der Name der App ist `AAutoDemo`
>
> ## Funktionale Eigenschaften der App
>
> - Die App unterstützt die Darstellung über AndroidAuto.
> - Die App gibt sich gegenüber AndroidAuto als eine `POI` App aus.
> - Die App ermittelt alle Sensortypen.
>   - Ohne Verbindung zu AndroidAuto werden die Sensortypen des Smartphones ermittelt,
>   - sobald die Verbindung zu AndroidAuto hergestellt ist, werden die Sensortypen ermittelt,
>     die AndroidAuto bereitstellt.
> - Die App stellt die aktuellen Werte aller ermittelten Sensortypen dar und aktualisiert
>   die Werte alle 3s.

### 2.2 Ergebnis

Claude Code formulierte einen ausführlichen Prompt mit sechs Abschnitten:

1. Projektgrundlagen
2. Android-Auto-Integration als POI-App
3. Sensorerkennung
4. Anzeige und Aktualisierung
5. Architektur und Qualität
6. Dokumentation

Dabei wurden folgende offene Punkte festgelegt:

- **Technische Basis:** Android for Cars App Library mit `CarHardwareManager` (`CarInfo`,
  `CarSensors`). Android Auto stellt nur einen festen Satz an Fahrzeugdaten bereit, keine
  beliebige Sensorliste.
- **Smartphone-Anzeige während einer Android-Auto-Verbindung:** Das Smartphone zeigt die
  Android-Auto-Werte und den Hinweis „Verbunden mit Android Auto“.
- **Gemeinsame Datenhaltung:** Ein Repository mit `StateFlow` teilt die Daten zwischen
  Car-Session und Activity.
- **Package-Name:** zunächst ein Platzhalter.

Der Benutzer speicherte den Prompt als [Auftrag.md](Auftrag.md) und trug dabei das Package
`de.achalmgucker.aautodemo` ein.

---

## 3. Schritt 2 – Auftrag ausführen

### 3.1 Angabe des Benutzers

> Führe den Auftrag aus der Datei 'Auftrag.md' aus.

### 3.2 Vorgehen

1. **Umgebung geprüft**
   - Android Studio 2026.2 mit JBR 25 (`C:\Program Files\Android\Android Studio1\jbr`)
   - Android SDK mit Platform 37 (Android 17)
   - `JAVA_HOME` ist nicht gesetzt.
2. **Aktuelle stabile Versionen ermittelt** (Google Maven, Maven Central, services.gradle.org):

   | Komponente | Version |
   |---|---|
   | Gradle (Wrapper) | 9.9.1 |
   | Android Gradle Plugin | 9.5.1 (integriertes Kotlin) |
   | Kotlin / Compose-Compiler-Plugin | 2.4.21 |
   | Compose BOM | 2026.09.00 |
   | Car App Library (`app`, `app-projected`) | 1.7.0 |
   | core-ktx / lifecycle / activity-compose | 1.19.1 / 2.11.0 / 1.13.0 |
   | kotlinx-coroutines | 1.11.0 |
   | JUnit | 4.13.2 |

3. **API geprüft:** Die Quellen der Car App Library 1.7.0 wurden heruntergeladen und
   ausgewertet. Geprüft wurden Signaturen, Builder, `@RequiresCarApi`- und
   `@ExperimentalCarApi`-Annotationen sowie die Template-APIs.
4. **Projekt erstellt:** Gradle-Konfiguration, Manifest, Ressourcen, Kotlin-Quellcode,
   Unit-Tests und README.
5. **Gebaut, Fehler und Lint-Warnungen behoben** (Abschnitt 6).

### 3.3 Wesentliche Umsetzungsentscheidungen

- **Android Auto**
  - **Anmeldung:** `CarAppService` mit Kategorie `androidx.car.app.category.POI`, `minCarApiLevel = 3`
    und `automotive_app_desc.xml`.
  - **HostValidator:** Debug-Builds lassen jeden Host zu (`ALLOW_ALL_HOSTS_VALIDATOR`). Release-Builds
    nutzen eine eigene Allowlist in `hosts_allowlist.xml`, kopiert aus der Car App Library, weil
    deren Liste privat ist.
  - **Fahrzeugdaten:** Erfasst werden 23 Werte aus `CarInfo` und `CarSensors`. Die Status
    UNKNOWN, UNAVAILABLE und UNIMPLEMENTED erscheinen als „nicht verfügbar“.
  - **Robustheit:** Nicht unterstützte APIs und fehlende Berechtigungen werden abgefangen.
  - **Darstellung:** Die Startseite zeigt sechs Sensorgruppen. Überschreitet eine Gruppe das
    Host-Limit (`CONTENT_LIMIT_TYPE_LIST`), wird sie auf mehrere Seiten verteilt.
  - **Aktualisierung:** Alle 3 s wird `invalidate()` aufgerufen. Template-Typ und Zeilenanzahl
    bleiben gleich, damit das als Refresh zählt und nicht aufs Step-Limit angerechnet wird.
  - **Lebenszyklus:** Die Listener werden in `onDestroy` der Session abgemeldet.
- **Smartphone**
  - **Erfassung:** `getSensorList(Sensor.TYPE_ALL)` liefert alle Sensoren. Die Ereignisse laufen
    über einen `HandlerThread`. Sensoren, die nur einmal auslösen, werden nach jedem Ereignis per
    `requestTriggerSensor` neu angefordert.
  - **Lebenszyklus:** Die Sensoren sind nur registriert, solange die Activity sichtbar ist und
    keine Android-Auto-Verbindung besteht.
  - **UI:** Jetpack Compose mit Material 3. Sie zeigt eine Statuskarte, eine Karte zum Anfordern
    der Berechtigungen und pro Sensor eine Karte mit Name, Typ, Hersteller und Werten.
- **Daten und Aktualisierung**
  - **Zwischenspeicher:** Die Sensoren schreiben ereignisbasiert in einen thread-sicheren
    `ReadingCache`.
  - **Ticker:** Die `StateFlow`s des Repositorys geben alle 3 s einen Schnappschuss aus. Dank
    `WhileSubscribed` läuft der Ticker nur, solange jemand die Daten anzeigt.
- **Berechtigungen:** `CAR_SPEED`, `CAR_FUEL`, `CAR_MILEAGE`, `ACCESS_FINE_LOCATION` und
  `ACCESS_COARSE_LOCATION`. Zusätzlich `ACTIVITY_RECOGNITION` für den Schrittzähler; diese
  Berechtigung war im Auftrag nicht genannt.

---

## 4. Schritt 3 – Erstes Sitzungsprotokoll

### 4.1 Angabe des Benutzers

> Erstelle ein Sizungsprotokoll von der aktuellen Sitzung und speichere es im Markdownformat im aktuellen Verzeichnis unter dem Namen 'Sitzungsprotokoll_01.md'.

### 4.2 Ergebnis

[Sitzungsprotokoll_01.md](Sitzungsprotokoll_01.md) wurde erstellt. Es enthält Ziel, Ablauf,
Artefakte, Probleme, Prüfergebnisse und offene Punkte.

---

## 5. Schritt 4 – GPS-Koordinaten ergänzen

### 5.1 Angabe des Benutzers

> Die GPS Koordinaten des Standorts sollen ebenfalls mit den Sensorwerten ausgegeben werden. Bei Verbindung mit AndroidAuto soll hierfür die Fahrzeugposition verwendet werden.

### 5.2 Umsetzung

- **Neue Klasse [PhoneLocationSource.kt](app/src/main/java/de/achalmgucker/aautodemo/sensors/PhoneLocationSource.kt):**
  - liest die GPS-Position des Smartphones über den `LocationManager`, ohne Google Play Services
  - bevorzugt den Fused Provider, sonst GPS bzw. Netzwerk
  - fordert alle 3 s eine Position mit `QUALITY_HIGH_ACCURACY` an
  - zeigt bis zum ersten Fix die letzte bekannte Position
  - zeigt „nicht verfügbar“, wenn die Berechtigung fehlt oder die Ortung ausgeschaltet ist; das
    Aus- und Wiedereinschalten des Providers wird berücksichtigt
- **Einbindung in `PhoneSensorCollector`:**
  - Die Position ist der erste Listeneintrag („GPS-Position (Smartphone)“).
  - Sie startet und stoppt zusammen mit den übrigen Smartphone-Sensoren.
- **Android Auto:**
  - Die Fahrzeugposition aus `CarHardwareLocation` wurde schon erfasst. Sie heißt jetzt
    „GPS-Position (Fahrzeug)“ und steht ebenfalls an erster Stelle der Liste.
  - Auf dem Fahrzeugdisplay bleibt sie in der Gruppe „Standort“.
- **Einheitliches Format:** Die neue Funktion `ValueFormatter.formatCoordinates()` formatiert
  beide Positionen gleich, z. B. `52,51627° N, 13,37770° O (±5 m)`.
- **Texte:** neue Strings `phone_location` und `location_type`; `car_location` und
  `permission_hint` angepasst.
- **Tests:** ein neuer Test für das Koordinatenformat, außerdem eine Prüfung, dass die
  Fahrzeugposition an erster Stelle steht.
- **Doku:** Die [README.md](README.md) beschreibt jetzt die GPS-Position und die
  Standortberechtigung.

### 5.3 Hinweis zum Verhalten

Liefert das Fahrzeug keine Position, zeigt die App „nicht verfügbar“. Sie greift dann nicht auf
das GPS des Smartphones zurück. Das kommt vor allem in der Desktop Head Unit häufig vor. Ein
solcher Rückgriff wurde angeboten, ist aber noch nicht umgesetzt.

---

## 6. Schritt 5 – Zweites Sitzungsprotokoll

### 6.1 Angabe des Benutzers

> Bitte erstelle ein aktualisiertes Sitzungsprotokoll, das auch meine Angaben enthält, und speichere es im aktuellen Verzeichnis als 'Sitzungsprotokoll_02.md'.

### 6.2 Ergebnis

[Sitzungsprotokoll_02.md](Sitzungsprotokoll_02.md) wurde erstellt. Es enthält alle bis dahin
gemachten Benutzerangaben im Wortlaut sowie den Abschnitt zur GPS-Erweiterung.

---

## 7. Schritt 6 – Alternative App-Typen für den Play Store

### 7.1 Angabe des Benutzers

> Gibt es einen anderen App-Typ, den Googles Qualitätsrichtlinien für eine AndroidAuto App akzeptieren, der einen Funktionsumfang entsprechend der AAutoDemo App hat und der im Google Play Store veröffentlicht werden könnte?

### 7.2 Vorgehen

- Die App-Kategorien der Car App Library 1.7.0 wurden aus den Quellen ermittelt:
  `NAVIGATION`, `POI`, `PARKING`, `CHARGING`, `IOT`, `WEATHER`, `MESSAGING`, `CALLING`,
  `SETTINGS`, `FEATURE_CLUSTER`.
- Ausgewertet wurden die aktuellen Google-Seiten. Die Seiten haben kein Änderungsdatum; die
  jüngste Änderungsnotiz stammt vom September 2026.
  - [Supported app categories](https://developer.android.com/training/cars)
  - [Build apps with the Car App Library](https://developer.android.com/training/cars/apps)
  - [Car app quality guidelines](https://developer.android.com/docs/quality-guidelines/car-app-quality)

### 7.3 Ergebnis

**Antwort: Nein.** Kein zugelassener App-Typ deckt eine reine Sensor- und Fahrzeugdatenanzeige ab.

- **Feste Kategorien:** Eine App muss einer unterstützten Kategorie angehören, sonst wird sie
  nicht für Android Auto gelistet.
- **Keine passende Kategorie:** Es gibt keine Kategorie für Fahrzeuginfo, Diagnose oder
  Sensordaten.
- **Regel `PC-1`** (alle Kategorien): „The app must not include features outside the app types
  intended for cars.“

| Kategorie (Android Auto, Play Store) | Eignung für AAutoDemo |
|---|---|
| Media, Messaging, Calling (letztere Labs, nur Test-Tracks) | nein, andere Funktion |
| Navigation | nein, erfordert echte Navigation |
| POI (Parken, Laden, Tanken u. a.) | nur mit echten Orten (`PF-1`: „meaningful functionality relevant to driving“) |
| Weather | nur mit Wetterinhalten zum Standort oder zur Route (`WE-1` bis `WE-5`) |
| IoT | nein, gedacht für die Steuerung vernetzter Geräte (`IT-1`) |
| Games (geparkt, seit September 2026 allgemein verfügbar) | nein |

### 7.4 Empfohlene Alternativen

Fahrzeugdaten dürfen nur als Hilfe für eine zugelassene Hauptfunktion dienen:

1. **POI-App „Tanken/Laden in Reichweite“** (empfohlen, nah am vorhandenen Code):
   - Stationen um die Fahrzeugposition, gefiltert nach `EnergyLevel` (Reichweite, Akku- und
     Tankstand)
   - passende Ladeanschlüsse aus `EnergyProfile`
   - Darstellung mit `PlaceListMapTemplate`
   - neu erforderlich wäre eine Datenquelle für die Stationen
2. **Wetter-App** für die Fahrzeugposition bzw. Route
   (`androidx.car.app.category.WEATHER`). Fahrzeugdaten spielen dabei kaum eine Rolle.

In beiden Varianten müssten die Rohsensorwerte entfallen (Beschleunigung, Gyroskop,
Smartphone-Sensoren). Für die eigene Nutzung bleibt AAutoDemo unverändert verwendbar, über
Installation per Android Studio bzw. ADB und „Unbekannte Quellen“ in Android Auto.

Am Code wurde in diesem Schritt nichts geändert.

---

## 8. Aufgetretene Probleme und Lösungen

| Problem | Ursache | Lösung |
|---|---|---|
| Bash-Heredoc brach ab | Quoting-Konflikt im Shell-Aufruf | Dateien einzeln mit dem Write-Tool angelegt |
| `Unsupported escape sequence` in `settings.gradle.kts` | Regex `com\.android.*` ist in Kotlin-Strings ungültig | Backslash verdoppelt |
| `IOException: Invalid file path` (SdkLocator) | `sdk.dir` in `local.properties` falsch escaped | Pfad mit doppelten Backslashes neu geschrieben |
| Lint `PrivateResource` | `hosts_allowlist_sample` ist in der Car App Library privat | Eigene `hosts_allowlist.xml` angelegt |
| Lint `PluralsCandidate` | `%d Sensoren` war kein Plural | Als `plurals` angelegt bzw. `tools:ignore` |
| Lint `ExportedService` | Ein CarAppService muss exportiert sein | `tools:ignore` mit Kommentar (Absicherung über HostValidator) |
| Lint `DataExtractionRules`, `UnusedResources` | veraltetes `allowBackup`, ungenutzter String | Beides entfernt |

Bei der GPS-Erweiterung traten keine Probleme auf.

---

## 9. Projektstruktur (aktueller Stand)

```
AAutoDemo/
├── Vorarbeiten.md, Auftrag.md, README.md, Sitzungsprotokoll_01.md … Sitzungsprotokoll_03.md
├── settings.gradle.kts, build.gradle.kts, gradle.properties, local.properties, .gitignore
├── gradle/libs.versions.toml, gradle/wrapper/*, gradlew, gradlew.bat
└── app/
    ├── build.gradle.kts, proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/ (strings.xml, hosts_allowlist.xml, themes.xml, colors.xml,
        │   │         xml/automotive_app_desc.xml, Launcher-Icon, ic_sensor)
        │   └── java/de/achalmgucker/aautodemo/
        │       ├── AAutoDemoApp.kt
        │       ├── data/    SensorReading, ReadingCache, SensorRepository
        │       ├── sensors/ PhoneSensorCollector, PhoneSensorTypes, PhoneLocationSource (neu)
        │       ├── car/     AAutoDemoCarAppService, SensorSession, CarTemplates,
        │       │            SensorGroupListScreen, SensorGroupScreen, CarSensorCollector, CarReadingMapper
        │       ├── phone/   MainActivity, MainScreen
        │       └── ui/      ValueFormatter, theme/Theme
        └── test/  ValueFormatterTest, PhoneSensorTypesTest, CarReadingMapperTest, PagingTest, ReadingCacheTest
```

---

## 10. Prüfergebnisse (nach Schritt 4)

Geprüft wurde mit `./gradlew assembleDebug testDebugUnitTest lintDebug`. Den Release-Build
(`assembleRelease`) hat zuletzt der Lauf in Schritt 2 geprüft.

- **Build:** erfolgreich
- **Unit-Tests:** 32 von 32 bestanden

  | Testklasse | Tests |
  |---|---|
  | CarReadingMapperTest | 11 |
  | ValueFormatterTest | 9 |
  | PhoneSensorTypesTest | 5 |
  | PagingTest | 4 |
  | ReadingCacheTest | 3 |

- **Lint:** keine Fehler, keine Warnungen

---

## 11. Offene Punkte und nächste Schritte

- [ ] **Test auf echtem Gerät und in der DHU steht noch aus.** Bisher wurde nur gebaut und mit
      Unit-Tests geprüft. Anleitung siehe [README.md](README.md).
- [ ] Prüfen, welche Fahrzeugwerte und ob eine Fahrzeugposition in DHU bzw. Fahrzeug
      tatsächlich ankommen.
- [ ] Entscheiden, ob bei fehlender Fahrzeugposition ersatzweise die Smartphone-Position
      angezeigt werden soll.
- [ ] Optional `JAVA_HOME` auf das JBR von Android Studio setzen.
- [ ] Entscheiden, ob AAutoDemo zu einer veröffentlichbaren App umgebaut werden soll (siehe
      Abschnitt 7.4). Empfohlen ist eine POI-App „Tanken/Laden in Reichweite“. Ein Umbauplan
      wurde angeboten, ist aber noch nicht beauftragt.
- [ ] Optional ein Git-Repository anlegen; eine `.gitignore` ist vorhanden.
