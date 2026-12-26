# Slopscanner: zwei Apps, ein Kern

**Regel: Jede Änderung, die Benutzer sehen, kommt in beide Apps.** Geht das nicht im selben Schritt, steht die Lücke unten bei den Unterschieden.

1. Gehört es in den gemeinsamen Kern [core](core)? Alles, was Daten erzeugt oder verändert, steht dort genau einmal in Kotlin: Seite finden, Begradigen, Layout, Text, Export, Speicher, Ablauf eines offenen Dokuments.
2. Oberfläche und Systemdienste gibt es zweimal: [app](app) in Kotlin mit Jetpack Compose, [ios](ios) in Swift mit SwiftUI. Dann beide anpassen.
3. Texte stehen in `app/src/main/res/values*/strings.xml` und `ios/Slopscanner/Resources/Localizable.xcstrings`, immer auf Deutsch, Englisch und Spanisch.
4. Die Version steht in `app/build.gradle.kts` und `ios/project.yml` und ist gleich. `versionCode` und `CURRENT_PROJECT_VERSION` zählen jeweils für sich weiter.

## Prüfen

Vor jedem Commit am Kern beide Seiten testen und beide Apps bauen:

```sh
./gradlew :core:testAndroidHostTest :core:iosSimulatorArm64Test :app:assembleDebug
```

Der Build und die Tests der iOS-App stehen in der [README](README.md#ios). [SlopscannerTests](ios/SlopscannerTests) prüft nur, was es allein in Swift gibt. Testbilder sind immer synthetisch, nie echte Dokumente.

**Regel: Dokumente von einem echten Handy kommen nie in ein Arbeitsverzeichnis dieses Repos**, auch nicht kurz. T3 Code sichert dort jede Datei in Git, die nicht ignoriert wird. Kopien gehören in den temporären Ordner des Threads und werden nach dem Messen gelöscht. Die `.gitignore` schützt nur die Ordner `phone` und `scans`.

## Wo steht was?

| Aufgabe | Android | iOS |
| --- | --- | --- |
| Text und Zeilen finden | `core/src/androidMain` ML Kit | `core/src/iosMain` Vision; `BlockFinder` fügt Zeilen zu Absätzen zusammen, das macht ML Kit selbst |
| Route auf einer Wanderkarte; alles außer Oberfläche und Netzzugriff steht in `route` im Kern | `ui/route`, `route/UrlWebClient` in `core/src/androidMain` | `Route`, `route/SessionWebClient` in `core/src/iosMain` |
| Zugangskarte eines Hotels; PINs findet `finding/PinFinder`, Aufenthalt, Ortssuche und Erinnerung stehen in `stay` im Kern | `ui/stay`; `reminder` lässt die Play-Dienste den Ort beobachten | `Stay`; `StayNotifier` übergibt Ort und Text an iOS |
| QR-Codes finden; das Vergrößern für sehr kleine steht in `recognition/CodeSearch` im Kern | `recognition/MlKitCodeLocator` in `core/src/androidMain` | `recognition/VisionCodeLocator` in `core/src/iosMain` |
| Kontakt aus einer Visitenkarte; was darauf steht, finden `contact` und `session/DocumentContacts` im Kern | `contact/ContactIntent`, `ui/document/ContactSaver` | `Document/ContactSheet`, `Document/SystemContact` |
| Fotos und PDFs laden, Pixel, Schriften, Zeichnen | `core/src/androidMain` Bitmap, Canvas | `core/src/iosMain` Core Graphics, Core Text |
| Sprachmodell für „Genau lesen“, Zusammenfassungen, Fragen und Termine; die Prompts stehen in `summary` und `recognition` im Kern. Die Sprache der Antwort kommt aus dem Text `prompt_language` | `recognition/GemmaModel`, `model` | `Model` |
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
