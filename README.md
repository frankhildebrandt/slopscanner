<img src="assets/icon.svg" width="64" height="64" alt="">

# Slopscanner

Android-App, die fotografierte Dokumente offline in formatierten Text verwandelt.

- **Scannen:** beliebig viele Seiten pro Dokument, automatisch zugeschnitten und entzerrt
- **Lesen:** Überschriften, fett, kursiv, Listen und Tabellen werden erkannt. Handschrift liest ein lokales Sprachmodell.
- **Prüfen:** zwischen Text und Foto jeder Seite umschalten und den Text korrigieren
- **Exportieren:** PDF (Originalfoto mit durchsuchbarem Text oder neu formatiert), Word, Markdown

## Was braucht Internet?

Das Lesen läuft immer auf dem Gerät. Nur zwei Dinge werden je einmal geladen:

- Das Scanner-Modul der Google-Play-Dienste beim ersten „Scannen“. Der Import aus der Galerie geht auch ohne.
- Das Sprachmodell [Gemma 4 E2B](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm) für „Genau lesen“ (2,5 GB, nur über WLAN).

## Bauen

Voraussetzungen: JDK 17 und Android SDK. Die App läuft ab Android 12 auf 64-Bit-ARM-Geräten.

```sh
./gradlew testDebugUnitTest   # Tests
./gradlew installDebug        # auf dem angeschlossenen Gerät installieren
```

## Aufbau

| Paket | Aufgabe |
| --- | --- |
| `recognition` | Zuschnitt, Texterkennung mit ML Kit und Gemma, Layout und Hervorhebungen |
| `document` | Markdown als gemeinsames Format, Umwandlung in HTML, Word und PDF |
| `storage` | Gespeicherte Scans, ein Ordner je Dokument |
| `model` | Download und Prüfung des Sprachmodells |
| `export` | Speichern, Teilen, Drucken |
| `ui` | Bibliothek und Dokumentansicht mit Jetpack Compose |

## Grenzen

- Unsaubere Handschrift wird nicht fehlerfrei gelesen. Vergleiche den Text mit dem Foto.
- Fett und kursiv werden nur in gedrucktem Text erkannt.

## Lizenz

[MIT](LICENSE). Das Sprachmodell Gemma 4 E2B gehört nicht zum Repo und steht unter Apache 2.0.

Created in [T3 Code](https://t3.codes).
