# Sitzungsprotokoll 01 – Projekt AAutoDemo

| | |
|---|---|
| **Datum** | 15.11.2026 |
| **Projektverzeichnis** | `C:\Users\wolli\AndroidStudioProjects\AAutoDemo` |
| **Werkzeug** | Claude Code (VS Code), Modell Claude Opus 5.5 |
| **Ergebnis** | Baubares Android-Studio-Projekt; Build, Unit-Tests und Lint ohne Fehler |

---

## 1. Ziel der Sitzung

Eine Android-App `AAutoDemo` sollte entstehen. Grundlage waren die Anforderungen in
[Vorarbeiten.md](Vorarbeiten.md):

- lauffähig ab Android 13, aktuelles Android-Studio-Projektformat, Kotlin
- Darstellung über Android Auto, Anmeldung als **POI-App**
- Ermittlung aller Sensortypen: ohne Verbindung die des Smartphones, mit Verbindung die von
  Android Auto bereitgestellten
- Anzeige der aktuellen Werte, Aktualisierung alle 3 s

## 2. Ablauf

### 2.1 Prompt erstellen

Aus den Vorarbeiten entstand ein ausführlicher Prompt für Claude Code. Darin wurden diese
offenen Punkte festgelegt:

- **Technische Basis:** Android for Cars App Library mit `CarHardwareManager` (`CarInfo`,
  `CarSensors`). Android Auto stellt nur einen festen Satz an Fahrzeugdaten bereit, keine
  beliebige Sensorliste.
- **Smartphone-Anzeige während einer Android-Auto-Verbindung:** Das Smartphone zeigt die
  Android-Auto-Werte und den Hinweis „Verbunden mit Android Auto“.
- **Gemeinsame Datenhaltung:** Ein Repository mit `StateFlow` teilt die Daten zwischen
  Car-Session und Activity.
- **Display und Doku:** Listenlimits und Step-Limits des Fahrzeugdisplays werden beachtet.
  Die README beschreibt den Test mit der Desktop Head Unit (DHU).

Der Prompt wurde als [Auftrag.md](Auftrag.md) gespeichert. Als Package wurde dort
`de.achalmgucker.aautodemo` eingetragen.

### 2.2 Auftrag ausführen

1. **Umgebung geprüft**
   - Android Studio 2026.2 mit JBR 25 (`C:\Program Files\Android\Android Studio1\jbr`)
   - Android SDK mit Platform 37 (Android 17)
   - `JAVA_HOME` ist nicht gesetzt. Für Kommandozeilen-Builds wurde das JBR von Android Studio verwendet.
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
   `@ExperimentalCarApi`-Annotationen sowie die Header-, ActionStrip- und ListTemplate-APIs.
4. **Projekt erstellt:** Gradle-Konfiguration, Manifest, Ressourcen, Kotlin-Quellcode,
   Unit-Tests und README (Details in Abschnitt 3).
5. **Gebaut und Fehler behoben** (Abschnitt 4).
6. **Lint-Warnungen beseitigt** und alles abschließend geprüft.

## 3. Erstellte Artefakte

### 3.1 Projektstruktur

```
AAutoDemo/
├── settings.gradle.kts, build.gradle.kts, gradle.properties, local.properties, .gitignore
├── gradle/libs.versions.toml, gradle/wrapper/*, gradlew, gradlew.bat
├── README.md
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
        │       ├── sensors/ PhoneSensorCollector, PhoneSensorTypes
        │       ├── car/     AAutoDemoCarAppService, SensorSession, CarTemplates (RefreshingScreen, Paging),
        │       │            SensorGroupListScreen, SensorGroupScreen, CarSensorCollector, CarReadingMapper
        │       ├── phone/   MainActivity, MainScreen
        │       └── ui/      ValueFormatter, theme/Theme
        └── test/  ValueFormatterTest, PhoneSensorTypesTest, CarReadingMapperTest, PagingTest, ReadingCacheTest
```

### 3.2 Wesentliche Umsetzungsentscheidungen

- **Android Auto**
  - **Anmeldung:** `CarAppService` mit Kategorie `androidx.car.app.category.POI`, `minCarApiLevel = 3`
    und `automotive_app_desc.xml` mit `<uses name="template"/>`.
  - **HostValidator:** Debug-Builds lassen jeden Host zu (`ALLOW_ALL_HOSTS_VALIDATOR`). Release-Builds
    nutzen eine eigene Allowlist. Die Liste aus der Car App Library ist privat und wurde deshalb
    nach `hosts_allowlist.xml` kopiert.
  - **Fahrzeugdaten:** Erfasst werden 23 Werte aus `CarInfo` und `CarSensors`. Jeder `CarValue`
    ist ein eigener Eintrag. Die Status UNKNOWN, UNAVAILABLE und UNIMPLEMENTED erscheinen als
    „nicht verfügbar“.
  - **Robustheit:** Nicht unterstützte APIs und fehlende Berechtigungen werden abgefangen.
    `ExteriorDimensions` wird erst ab Car API Level 7 abgefragt.
  - **Darstellung:** Die Startseite zeigt sechs Sensorgruppen. Überschreitet eine Gruppe das
    Host-Limit (`CONTENT_LIMIT_TYPE_LIST`), wird sie auf mehrere Seiten verteilt. Ab Car API 7
    kommt `Header` zum Einsatz, darunter die älteren Titel-APIs.
  - **Aktualisierung:** Alle 3 s wird `invalidate()` aufgerufen. Template-Typ und Zeilenanzahl
    bleiben gleich, damit das als Refresh zählt und nicht aufs Step-Limit angerechnet wird.
  - **Lebenszyklus:** Die Listener werden beim Start der Session registriert und in `onDestroy`
    der Session abgemeldet. „Standort erlauben“ nutzt `CarContext.requestPermissions`.
- **Smartphone**
  - **Erfassung:** `getSensorList(Sensor.TYPE_ALL)` liefert alle Sensoren. Die Ereignisse laufen
    über einen `HandlerThread`. Sensoren, die nur einmal auslösen, werden nach jedem Ereignis per
    `requestTriggerSensor` neu angefordert.
  - **Lebenszyklus:** Die Sensoren sind nur registriert, solange die Activity mindestens im
    Zustand STARTED ist und keine Android-Auto-Verbindung besteht.
  - **Verbindungsstatus:** `CarConnection` wird prozessweit in der `Application` beobachtet.
  - **UI:** Compose mit Material 3 und dynamischen Farben. Sie zeigt eine Statuskarte, eine
    Karte zum Anfordern der Berechtigungen und pro Sensor eine Karte mit Name, Typ, Hersteller
    und Werten.
- **Daten und Aktualisierung**
  - **Zwischenspeicher:** Die Sensoren schreiben ereignisbasiert in einen thread-sicheren
    `ReadingCache`.
  - **Ticker:** Die `StateFlow`s des Repositorys geben alle 3 s einen Schnappschuss aus. Dank
    `WhileSubscribed` läuft der Ticker nur, solange jemand die Daten anzeigt.
- **Berechtigungen:** `CAR_SPEED`, `CAR_FUEL`, `CAR_MILEAGE`, `ACCESS_FINE_LOCATION` und
  `ACCESS_COARSE_LOCATION`. Zusätzlich `ACTIVITY_RECOGNITION` für den Schrittzähler; diese
  Berechtigung war im Auftrag nicht genannt.
- **Texte:** Alle UI-Texte stehen auf Deutsch in `strings.xml`, die Sensoranzahl als Plural.

## 4. Aufgetretene Probleme und Lösungen

| Problem | Ursache | Lösung |
|---|---|---|
| Bash-Heredoc brach ab | Quoting-Konflikt im Shell-Aufruf | Dateien einzeln mit dem Write-Tool angelegt |
| `Unsupported escape sequence` in `settings.gradle.kts` | Regex `com\.android.*` ist in Kotlin-Strings ungültig | Backslash verdoppelt (`com\\.android.*`) |
| `IOException: Invalid file path` (SdkLocator) | `sdk.dir` in `local.properties` falsch escaped | Pfad mit doppelten Backslashes neu geschrieben |
| Lint `PrivateResource` | `hosts_allowlist_sample` ist in der Car App Library privat | Eigene `hosts_allowlist.xml` angelegt |
| Lint `PluralsCandidate` | `%d Sensoren` war kein Plural | Als `plurals` angelegt; „x von y“-Texte mit `tools:ignore` |
| Lint `ExportedService` | Ein CarAppService muss exportiert sein | `tools:ignore` mit Kommentar (Absicherung über HostValidator) |
| Lint `DataExtractionRules`, `UnusedResources` | veraltetes `allowBackup`, ungenutzter String | Beides entfernt |

## 5. Prüfergebnisse

Geprüft wurde mit
`./gradlew clean assembleDebug assembleRelease testDebugUnitTest lintDebug`:

- **Build:** erfolgreich (`app-debug.apk`, `app-release-unsigned.apk`)
- **Unit-Tests:** 31 von 31 bestanden

  | Testklasse | Tests |
  |---|---|
  | CarReadingMapperTest | 11 |
  | ValueFormatterTest | 8 |
  | PhoneSensorTypesTest | 5 |
  | PagingTest | 4 |
  | ReadingCacheTest | 3 |

- **Lint:** keine Fehler, keine Warnungen

## 6. Offene Punkte und nächste Schritte

- [ ] **Test auf echtem Gerät und in der DHU steht noch aus.** In dieser Sitzung wurde nur
      gebaut und mit Unit-Tests geprüft. Anleitung siehe [README.md](README.md).
- [ ] Prüfen, welche Fahrzeugwerte DHU bzw. Fahrzeug tatsächlich liefern. Die DHU simuliert
      viele Sensoren nicht.
- [ ] Optional `JAVA_HOME` auf das JBR von Android Studio setzen, damit `gradlew` auch in der
      Kommandozeile ohne Zusatzangaben läuft.
- [ ] Für eine Play-Store-Veröffentlichung müssten die Qualitätsrichtlinien für POI-Apps erfüllt
      sein, die echte Orte voraussetzen. Die Demo ist für Entwicklung und Test gedacht.
- [ ] Optional ein Git-Repository anlegen. Das Verzeichnis ist noch keines; eine `.gitignore`
      ist vorhanden.
