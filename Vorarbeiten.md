Bitte erstelle mir einen Prompt, mit dem ich Claude Code bauftragen kann, mir eine Android App mit folgenden Eigenschaften zu erstellen:

## Grundlegende Eigenschaften des Projekts

- Android App lauffähig auf Geräten mit Android 13 oder höher.
- Projektformat für das aktuelle Android Studio verwenden.
- Bevorzugte Programmiersprache ist Kotlin.
- Der Name der App ist `AAutoDemo`

## Funktionale Eigenschaften der App

- Die App unterstützt die Darstellung über AndroidAuto.
- Die App gibt sich gegenüber AndroidAuto als eine `POI` App aus.
- Die App ermittelt alle Sensortypen.
  - Ohne Verbindung zu AndroidAuto werden die Sensortypen des Smartphones ermittelt,
  - sobald die Verbindung zu AndroidAuto hergestellt ist, werden die Sensortypen ermittelt,
    die AndroidAuto bereitstellt.
- Die App stellt die aktuellen Werte aller ermittelten Sensortypen dar und aktualisiert
  die Werte alle 3s.
