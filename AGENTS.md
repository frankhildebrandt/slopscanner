# Slopscanner: zwei Apps, ein Kern

**Regel: Jede Änderung, die Benutzer sehen, kommt in beide Apps.** Geht das nicht im selben Schritt, steht die Lücke unten bei den Unterschieden.

1. Gehört es in den gemeinsamen Kern [core](core)? Alles, was Daten erzeugt oder verändert, steht dort genau einmal in Kotlin: Seite finden, Begradigen, Layout, Text, Export, Speicher, Ablauf eines offenen Dokuments.
2. Oberfläche und Systemdienste gibt es zweimal: [app](app) in Kotlin mit Jetpack Compose, [ios](ios) in Swift mit SwiftUI. Dann beide anpassen.
3. Texte stehen in `app/src/main/res/values*/strings.xml` und `ios/Slopscanner/Resources/Localizable.xcstrings`, immer auf Deutsch, Englisch und Spanisch.
4. Die Version steht in `app/build.gradle.kts` und `ios/project.yml` und ist gleich. `versionCode` und `CURRENT_PROJECT_VERSION` zählen jeweils für sich weiter.

## Prüfen

Vor jedem Commit am Kern beide Seiten testen und beide Apps bauen.

```sh
./gradlew :core:testAndroidHostTest :core:iosSimulatorArm64Test :app:testDebugUnitTest :app:assembleDebug
```

Danach das Xcode-Projekt erzeugen und die [iOS-App im Simulator testen](README.md#ios). Der Gradle-Test für iOS prüft nur den Kern. [SlopscannerTests](ios/SlopscannerTests) prüft nur, was es allein in Swift gibt. Testbilder sind immer synthetisch, nie echte Dokumente.

**Regel: Dokumente von einem echten Handy kommen nie in ein Arbeitsverzeichnis dieses Repos**, auch nicht kurz. T3 Code sichert dort jede Datei in Git, die nicht ignoriert wird. Kopien gehören in den temporären Ordner des Threads und werden nach dem Messen gelöscht. Die `.gitignore` schützt nur die Ordner `phone` und `scans`.

- Gemeinsame Fälle gehören nach `core/src/commonTest`. Für Fotos, die eine echte Grafikbibliothek brauchen, gibt es `core/src/iosTest`. Der Android-Hosttest hat keine Android-Grafik.
- Bei einer `MutableList` im Kern kann der Android-Compiler für `removeLast()` die neuere Java-Methode wählen. Auf JDK 17 scheitert der Hosttest dann mit `NoSuchMethodError`. `removeAt(list.lastIndex)` funktioniert auch dort.
- Nach Textänderungen prüft `python3 .github/check_translations.py` die Sprachdateien beider Apps auf fehlende Einträge, Pluralformen und Platzhalter.
- Für Routen simuliert `FakeWeb` die Dienste. Nachzeichnen und Kalibrieren bleiben offline. Die manuelle Suche überspringt OCR und Ortssuche. Prüfe auch Abbruch, Drehen, erneutes Öffnen und ältere Routendateien. Teste Zugangsbeschränkungen in beiden Richtungen und an Kreuzungen. Unbekannte Lücken und bekannte Sperrungen haben unterschiedliche Markierungen. Die Abschnittsnummern auf Karte, in Weghinweisen und im GPX müssen übereinstimmen.
- Für das Sprachmodell liefern Testimplementierungen von `LanguageModel` die Antworten. Die Installer-Tests arbeiten mit kleinen Testdateien. Dafür braucht es weder das Modell noch einen Zugang zu Hugging Face.

## Lokales Sprachmodell

Dateiname, feste Revision, Download-Adresse, Prüfsumme und Kontextgröße für beide Apps stehen in [Gemma.kt](core/src/commonMain/kotlin/io/hildebrandt/slopscanner/recognition/Gemma.kt). Bei einem Modellwechsel prüfen, ob eine bereits installierte Datei weiterverwendet werden darf. Die Apps erkennen sie am Dateinamen.

Der Auftrag für „Genau lesen“ steht in [LanguageModel.kt](core/src/commonMain/kotlin/io/hildebrandt/slopscanner/recognition/LanguageModel.kt). [TextTask.kt](core/src/commonMain/kotlin/io/hildebrandt/slopscanner/summary/TextTask.kt) enthält die Aufträge für Fragen, Zusammenfassungen und Termine. `prompt_language` bestimmt die Antwortsprache. Jede Ausgabe enthält den gesamten bisherigen Text. Eine leere Antwort darf keine Korrektur löschen.

## Wo steht was?

| Aufgabe | Android | iOS |
| --- | --- | --- |
| Text und Zeilen finden | `core/src/androidMain` ML Kit | `core/src/iosMain` Vision; `BlockFinder` fügt Zeilen zu Absätzen zusammen, das macht ML Kit selbst |
| Route auf einer Wanderkarte; alles außer Oberfläche und Netzzugriff steht in `route` im Kern | `ui/route`, `route/UrlWebClient` in `core/src/androidMain` | `Route`, `route/SessionWebClient` in `core/src/iosMain` |
| Wanderkarten für die Suche ohne Netz; `route/OfflineMaps` im Kern lädt sie, `route/RoutePackage` liest sie. Das Format schreibt `build.py` im Repo [slopscanner-maps](https://github.com/frankhildebrandt/slopscanner-maps), beide Seiten müssen zusammenpassen | `ui/settings/MapsScreen`, `ui/settings/MapAreaLabel` | `Settings/MapsView`, `App/MapAreaLabel` |
| Zugangskarte eines Hotels; PINs findet `finding/PinFinder`, Aufenthalt, Ortssuche und Erinnerung stehen in `stay` im Kern | `ui/stay`; `reminder` lässt die Play-Dienste den Ort beobachten | `Stay`; `StayNotifier` übergibt Ort und Text an iOS |
| QR-Codes finden; das Vergrößern für sehr kleine steht in `recognition/CodeSearch` im Kern | `recognition/MlKitCodeLocator` in `core/src/androidMain` | `recognition/VisionCodeLocator` in `core/src/iosMain` |
| Kontakt aus einer Visitenkarte; was darauf steht, finden `contact` und `session/DocumentContacts` im Kern | `contact/ContactIntent`, `ui/document/ContactSaver` | `Document/ContactSheet`, `Document/SystemContact` |
| Fotos und PDFs laden, Pixel, Schriften, Zeichnen | `core/src/androidMain` Bitmap, Canvas | `core/src/iosMain` Core Graphics, Core Text |
| [Lokales Sprachmodell](#lokales-sprachmodell) laden, prüfen und ausführen | `recognition/GemmaModel`, `model` | `Model` |
| Startseite, Bibliothek, Suche, Tags, Verzeichnis | `ui/library`; was sie zeigen, sammelt `Overview` im Kern | `Library` |
| Einstellungen für die ganze App; gespeichert in `storage/Settings` im Kern, älteres komprimiert dort `storage/PhotoCompressor` | `ui/settings` | `Settings` |
| Übersicht, Tags ändern, Text, Nachbau, Daten, Zusammenfassung, Fragen, Vergleichen | `ui/document/Document*`, `TagSheet`, `Section*`, `Finding*`, `CompareSheet`, `HtmlView` | `Document` |
| Termine; Finden und Prüfen steht in `event` im Kern. Das Formular gehört der Kalender-App, deshalb braucht es keine Berechtigung | `ui/document/Event*`, `export/CalendarForm` | `Document/EventList`, `App/EventLabels`, `Export/CalendarForm` |
| Eine Seite, Editor, Falz | `ui/document/Page*`, `EditorScreen`, `MarkdownEditor`, `SplitView` | `Page` |
| Foto mit Zoom, Ablauf beim Import | `ui/ImportView`, `ui/document/Photo*`, `Zoom` | `Photo` |
| Aufnehmen mit Hinweisen, Modus und Licht; ob ein Foto vor einer Wand gedreht wird, entscheidet `capture/DeviceTilt` im Kern | `ui/capture`; `LensWatch` liest Licht und Schärfe, `TiltSensor` die Haltung des Geräts | `Capture`; Licht, Schärfe und Haltung in `PageCamera` |
| Wahl zwischen Kamera und Galerie | `ui/PhotoSources` | `Sources` |
| Teilen, Sichern, Drucken | `export` | `Export` |
| Fotos und PDFs aus anderen Apps annehmen | `storage/SharedFiles`, `MainActivity` | `ShareExtension` legt sie in `Shared/SharedFolder` ab, `Library/LibraryModel` holt sie dort. |
| Farben und Knöpfe | `ui/ScannerColors`, `ui/ActionBar` | `Resources/Assets.xcassets`, `App/Styles` |
| Zeilen, die es in Bibliothek und Dokument gibt | `ui/FindingItem`, `ui/SectionItem` | `App/FindingRow`, `App/SectionRow` |

Android-Pfade ohne `core` beginnen bei `app/src/main/java/io/hildebrandt/slopscanner`, iOS-Pfade bei `ios/Slopscanner`. `ShareExtension` und `Shared` liegen direkt in `ios`.

Der Android-Emulator zeigt mit `-virtualscene-poster wall=blatt.png` ein gemaltes Blatt an der Wand seiner virtuellen Kamera-Szene. Damit lässt sich die Führung beim Aufnehmen ausprobieren.

Die Mitteilung in Hotelnähe kommt im Emulator nur, wenn dort Google Maps offen ist, sonst fragen die Play-Dienste den Ort nicht ab: erst einen fernen Ort setzen, dann das Hotel.

## Gewollte Unterschiede

| Android | iOS | Grund |
| --- | --- | --- |
| Material 3 | Liquid Glass, ab iOS 26 | Jede App soll sich auf ihrem System zu Hause fühlen. Ohne ältere Versionen gibt es nur ein Aussehen. |
| Eigene Knöpfe für Sichern und Drucken | Teilen-Menü | Dort stehen „In Dateien sichern“ und „Drucken“ schon. |
| Neu formatiertes PDF nur in Standardgrößen | auch in Buchformaten | Nur der Android-Druckdienst hat diese Grenze. |
| Beim Teilen einer Route geht die Quellenangabe auch als Text mit | steht sie nur in der GPX-Datei | „In Dateien sichern“ würde dort den Text als zweite Datei ablegen. |
| „Öffnen mit“ im Dateimanager | nur „Teilen“ | „Dateien“ bietet dort nur Apps an, die das Original öffnen. Slopscanner arbeitet mit einer Kopie. |
| Der Text der Mitteilung in Hotelnähe entsteht beim Ankommen | beim Einschalten und bei jeder Änderung | Dort zeigt iOS die Mitteilung, ohne die App zu starten. Deshalb endet sie nach dem Aufenthalt auch erst beim nächsten Öffnen. |
| Für die Mitteilung in Hotelnähe muss der Standort immer erlaubt sein | nur beim Verwenden der App | Dort beobachtet iOS den Ort selbst. |
| Auslösegeräusch spielt die App | spielt iOS von selbst | Dort gehört es fest zur Aufnahme. |
| ML Kit sagt zu jedem Wort, wie sicher es ist | Vision meldet auch bei falsch gelesener Schrift volle Sicherheit. Unsicher ist ein Wort dort, wenn die ganze Seite und ihre Streifen verschieden gelesen werden. | Beides führt zu denselben Markierungen, aber nicht an genau denselben Stellen. |

## Fallen beim Kern auf iOS

- Swift sieht den Kern als Modul `ScannerCore` über den experimentellen Swift-Export von Kotlin. Kurze Namen dafür stehen in `App/Core.swift`.
- Listen von Enum-Werten stürzen in Swift ab. Übergib stattdessen Namen, wie in `TagNames.kt`.
- Standardwerte von Parametern gibt es in Swift nicht.
- Vision braucht einen gestarteten Simulator. Tests, die echte Fotos lesen, laufen deshalb nicht mit `iosSimulatorArm64Test`.
- Im Simulator findet Vision keine QR-Codes („Could not create inference context“). Zum Ausprobieren hilft dort vorübergehend `revision = 1u` in `VisionCodeLocator`.
- Der Simulator löst keine Mitteilungen aus, die an einem Ort hängen. Die Ankunft am Hotel muss deshalb auf ein echtes iPhone. Das Antippen lässt sich mit `simctl push` prüfen: `scan` ist dort die ID des Scans.
- Eine Share Extension darf nur wenig Speicher belegen, deshalb kennt sie den Kern nicht und reicht Dateien nur weiter. `extensionContext.open` öffnet von dort keine App, `UIWindowScene.open` schon.
- Der Simulator hat keine Kamera. Was sie betrifft, muss auf ein echtes iPhone. Wann ausgelöst wird, entscheidet aber `CaptureGuide` im Kern, und das prüfen Tests mit gemalten Bildern. Jeder neue Zugriff auf geschützte Daten braucht eine Begründung in `ios/project.yml` und `InfoPlist.xcstrings`, sonst beendet iOS die App.
