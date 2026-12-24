<img src="assets/icon.svg" width="64" height="64" alt="">

# Slopscanner

Android-App, die fotografierte Dokumente offline in formatierten Text verwandelt.

- **Scannen:** beliebig viele Seiten pro Dokument, automatisch zugeschnitten und entzerrt, auch zerknitterte Kassenbons
- **Glätten:** Zeilen und Ränder werden gerade, Tischreste und Schatten verschwinden, Papier wird weiß. Farbfotos auf der Seite bleiben farbig. Zur Wahl stehen Farbe, Graustufen, Schwarzweiß und Unbearbeitet.
- **Format erkennen:** A3 bis A6, B5, DL, Letter, Legal und gängige europäische Buchformate. Das Original-PDF hat genau diese Größe.
- **Lesen:** Überschriften, fett, kursiv, Listen und Tabellen werden erkannt. Handschrift liest ein lokales Sprachmodell. Eine Linie auf dem Foto zeigt, wie weit es ist.
- **Bücher:** Doppelseiten werden in zwei Seiten geteilt. Seitenzahlen und Kolumnentitel stehen nicht im Text, Sätze und getrennte Wörter laufen über den Seitenwechsel weiter. Die gedruckte Seitenzahl erscheint als Marke im Text.
- **Belege:** Rechnungen und Kassenbons heißen von selbst nach Datum und Aussteller, zum Beispiel „2026-03-14 Hotel Adler“. So heißt auch die exportierte Datei. Der Name lässt sich ändern.
- **Ordnen:** alle Seiten auf einen Blick, auch nachträglich hinzufügen, ersetzen, löschen und durch Halten und Ziehen verschieben. Dokumente lassen sich umbenennen.
- **Prüfen:** den Text am Stück lesen. Ein Tipp auf einen Absatz oder eine Tabellenzeile zeigt die passende Stelle im Foto, und der Text lässt sich gleich dort korrigieren.
- **Exportieren:** mit einem Tipp als PDF teilen, oder PDF (Originalfoto mit durchsuchbarem Text oder neu formatiert), Word, Markdown
- **Sprachen:** Deutsch, Englisch, Spanisch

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
| `page` | Doppelseiten teilen, Begradigen, Licht ausgleichen, Papier- und Buchformate |
| `recognition` | Zuschnitt, Texterkennung mit ML Kit und Gemma, Layout, Seitenzahlen und Hervorhebungen |
| `document` | Markdown als gemeinsames Format, Umwandlung in HTML, Word und PDF |
| `storage` | Neue Seiten aufnehmen, gespeicherte Scans mit einem Ordner je Dokument |
| `model` | Download und Prüfung des Sprachmodells |
| `export` | Speichern, Teilen, Drucken |
| `ui` | Bibliothek und Dokumentansicht mit Jetpack Compose |

## Grenzen

- Ein Foto verrät nicht, wie groß ein Blatt ist. Das Format wird aus dem Seitenverhältnis und der Schriftgröße geschätzt und lässt sich mit einem Tipp ändern.
- Android druckt nur auf Standardgrößen. Das neu formatierte PDF eines Buchs ist deshalb A5 oder B5.
- Eine Doppelseite wird am Schatten im Falz oder an aufeinanderfolgenden Seitenzahlen erkannt. Fehlt beides, bleibt sie eine Seite und lässt sich in der Fotoansicht von Hand trennen.
- Der Name eines Belegs stammt aus dem erkannten Text. Ist das Datum nicht lesbar, wird die Überschrift genommen.
- Unsaubere Handschrift wird nicht fehlerfrei gelesen. Vergleiche den Text mit dem Foto.
- Fett und kursiv werden nur in gedrucktem Text erkannt.

## Entwürfe

Die Boards in [docs/design](docs/design) zeigen, wohin sich die Oberfläche entwickelt. Sie sind mit einem Bildmodell entstanden und kein genaues Abbild der App.

## Lizenz

[MIT](LICENSE). Das Sprachmodell Gemma 4 E2B gehört nicht zum Repo und steht unter Apache 2.0.

Created in [T3 Code](https://t3.codes).
