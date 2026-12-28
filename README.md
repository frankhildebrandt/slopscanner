<img src="assets/icon.svg" width="64" height="64" alt="">

# Slopscanner

App für Android und iPhone, die fotografierte Dokumente offline in formatierten Text verwandelt. Für Android gibt es sie als [APK](https://github.com/frankhildebrandt/slopscanner/releases), fürs iPhone bisher nur zum [Selbstbauen](#ios).

Die App ist noch jung: Android wurde bisher nur im Emulator getestet, das iPhone auf einem einzigen Gerät.

- **Scannen:** beliebig viele Seiten pro Dokument, auch zerknitterte Kassenbons. Beim Aufnehmen ist zu sehen, wie die Seite gefunden, zugeschnitten, entzerrt und gelesen wird. Auf Android lassen sich Fotos und PDFs auch aus anderen Apps teilen, auf dem iPhone lief das bisher nur im Simulator.
- **Assistent beim Aufnehmen:** Die Kamera füllt den ganzen Bildschirm, umrandet die Seite und sagt, was für ein gutes Foto noch fehlt. Über dem Auslöser steht, wie viel sie selbst macht. „Von Hand“: nur der Auslöser. „Auto“: Sie lässt dich so nah herangehen, bis die Seite das Bild füllt, bittet dich bei quer liegenden Seiten, das Gerät zu drehen, und löst aus, sobald du stillhältst. „Vollassistent“: Sie schaltet bei Dunkelheit auch das Licht ein und achtet auf Spiegelungen und schräge Sicht. Bei jedem Foto ist das Auslösegeräusch zu hören, außer das Gerät ist stumm.
- **Saubere Seiten:** Vom Foto bleibt nur das Papier, von oben gesehen. Tisch, Buchdeckel und Nachbarseiten verschwinden, Zeilen und Ränder werden gerade, auch wenn ein Brief an seinen Falten absteht. Papier wird weiß, Karten und farbige Flächen behalten ihren Ton. Quer oder kopfüber fotografierter Druck wird aufrecht gedreht. Farbfotos auf der Seite bleiben farbig. Zur Wahl stehen Farbe, Graustufen, Schwarzweiß und Unbearbeitet. Beim Ausrichten, Glätten und Aufbereiten kann man zusehen. Das Foto bleibt erhalten, der Knopf „Original“ auf einer Seite zeigt es. Mit „Neu verarbeiten“ bekommen ältere Scans aus ihren Fotos, was die App inzwischen dazugelernt hat.
- **Tafeln:** Whiteboards, Kreidetafeln und Flipcharts werden an der Wand gefunden, ausgeschnitten und gerade gerückt. Aus Kreide auf dunklem Grund wird dunkle Schrift auf Weiß, farbige Kreide behält ihren Farbton. „Unbearbeitet“ zeigt die Tafel, wie sie war. Hältst du das Gerät vor der Wand quer, steht das Foto trotzdem aufrecht.
- **Zerknittertes Papier:** „Linien gerade ziehen“ im Menü eines Dokuments folgt den Rändern des Textes, jeder Zeile und jeder gedruckten Linie und verzerrt die Seite, bis sie gerade sind. Das hilft bei geknickten Belegen, Formularen und Tabellen. Absichtlich gebogene Schrift würde dabei verbogen, deshalb ist es ab Werk aus.
- **Format erkennen:** A3 bis A6, B5, DL, Letter, Legal und gängige europäische Buchformate. Das PDF hat genau diese Größe.
- **Lesen:** Überschriften, fett, kursiv, Listen, Tabellen und mehrere Spalten werden erkannt. Handschrift liest ein lokales Sprachmodell. Eine Linie auf dem Foto zeigt, wie weit es ist.
- **Bücher:** Doppelseiten werden in zwei Seiten geteilt. Seitenzahlen und Kolumnentitel stehen nicht im Text, Sätze und getrennte Wörter laufen über den Seitenwechsel weiter. Die gedruckte Seitenzahl erscheint als Marke im Text.
- **Belege:** Rechnungen und Kassenbons heißen von selbst nach Datum und Aussteller, zum Beispiel „2026-03-14 Hotel Adler“. So heißt auch die exportierte Datei. Der Name lässt sich ändern.
- **Daten:** Telefonnummern, E-Mail-Adressen, Websites, Anschriften und Bankkonten stehen unter „Gefundene Daten“. Ein Tipp ruft an, schreibt eine E-Mail, öffnet die Website oder zeigt den Ort auf der Karte. Alles lässt sich einzeln kopieren. QR-Codes werden ausgeschnitten und gespeichert, ihr Inhalt steht daneben.
- **Zugangskarten:** Auf der Karte eines Hotels oder einer Ferienwohnung findet die App die PINs, die Tage des Aufenthalts und den Namen des Hauses. Auf Wunsch zeigt eine Mitteilung Hotel, PIN und Datum, sobald du dort ankommst, auch bei geschlossener App. Steht keine Adresse auf der Karte, gibst du sie ein oder tippst im Hotel auf „Ich bin gerade hier“. Die Zimmernummer steht nicht darin, weil andere den Sperrbildschirm sehen können.
- **Termine:** Termine aus Einladungen, Briefen und Kalenderseiten stehen in der Übersicht des Dokuments, mit Uhrzeit und Ort, wenn sie dabeistehen. Ein Tipp öffnet das ausgefüllte Formular des Kalenders. Gespeichert wird erst dort. „Genauer suchen“ liest den Text zusätzlich mit dem Sprachmodell.
- **Visitenkarten:** Name, Firma, Position, Telefonnummern, E-Mail-Adressen, Website und Anschrift werden erkannt, auch aus QR-Codes mit einer vCard. „Kontakt übernehmen“ öffnet damit die Kontakte des Geräts. Dort legst du einen neuen Kontakt an oder ergänzt einen vorhandenen. Mehrere Karten in einem Dokument werden zu mehreren Kontakten. Deine Kontakte bekommt die App dabei nie zu sehen.
- **Ordnen:** alle Seiten auf einen Blick, auch nachträglich hinzufügen, drehen, ersetzen, löschen und durch Halten und Ziehen verschieben. Dokumente lassen sich umbenennen.
- **Startseite:** die letzten Scans mit Vorschau, die häufigsten Tags mit ihrer Anzahl und ein Verzeichnis. Es sammelt aus allen Scans PINs, Telefonnummern, E-Mail-Adressen, Websites, Anschriften, Bankkonten und QR-Codes. Unter jedem Eintrag stehen die Scans, aus denen er stammt.
- **Tags:** 51 Tags werden am Text erkannt, auf Deutsch, Englisch und Spanisch. Sie sagen, was ein Dokument ist, zum Beispiel Rechnung, Quittung, Vertrag, Visitenkarte oder Einkaufszettel, und worum es geht, zum Beispiel Tanken, Versicherung, Steuer oder Verein. Ein Dokument kann mehrere haben, und die Liste lässt sich nach jedem filtern. Was nicht sicher ist, bleibt ohne Tag. Im Menü eines Dokuments lassen sich die Tags ändern.
- **Suchen:** in Titel und Text aller Scans, ohne auf Groß- und Kleinschreibung oder Akzente zu achten. Ein Tipp öffnet gleich die passende Seite.
- **Prüfen:** durch die Seiten wischen, mit einem Doppeltipp vergrößern und den Text am Stück lesen. Über jeder Seite im Text führt „Original“ zu ihrem Bild und „Bearbeiten“ zu ihrem Text. Ein Tipp auf einen Absatz oder eine Tabellenzeile zeigt die passende Stelle im Foto, und der Text lässt sich gleich dort korrigieren.
- **Unsichere Stellen:** Wörter, die vielleicht falsch gelesen wurden, sind im Text gelb markiert. „Stellen prüfen“ führt von einer zur nächsten und zeigt jede neben dem Foto. „Stimmt so“ oder eine Korrektur nimmt die Markierung weg.
- **Nachbauen:** Die Seite wird mit echter Schrift neu gesetzt. Text, Linien, Tabellen und Bilder stehen dort, wo sie auf dem Papier sind. Was im Text gelöscht wird, verschwindet auch hier. Alle Seiten stehen untereinander, und „Original“ zeigt zum Vergleich den Scan.
- **Route aus einer Wanderkarte** – Tippe auf der fotografierten Karte den Start, einige Stellen der Linie und das Ziel an. Die App verfolgt die Linie und gleicht sie auf Wunsch mit den Wegen von OpenStreetMap ab. Mit geladenen Wanderkarten geht das ohne Internet: für die Schweiz, Österreich, Belgien, die Niederlande, Luxemburg und jedes deutsche Bundesland. Du kannst die Karte auch selbst ausrichten. Die Route mit ihren Weghinweisen steht in der Dokumentübersicht und lässt sich als GPX-Datei teilen.
- **Zusammenfassen:** Die Zusammenfassung sagt in wenigen Sätzen und Stichpunkten, worum es geht. Ein lokales Sprachmodell schreibt sie beim ersten Öffnen in der Sprache der App. Danach bleibt sie gespeichert. Ändert sich der Text oder die Sprache der App, bietet sie eine neue an.
- **Dokument fragen:** Stelle eine eigene Frage oder Aufgabe zum Text, zum Beispiel „Bis wann muss ich zahlen?“. Dasselbe Sprachmodell antwortet auf dem Gerät in der Sprache der App, wenn du keine andere verlangst. Die letzte Antwort bleibt gespeichert.
- **Exportieren:** mit einem Tipp als PDF teilen, oder als PDF (Scan mit durchsuchbarem Text, Nachbau oder neu formatiert), Word, Markdown
- **Speicherplatz:** Fotos werden ab Werk ohne Verlust gespeichert. In den Einstellungen steht, wie viel Platz die Dokumente belegen. Dort lassen sich neue Fotos gleich komprimieren und ältere Dokumente nachträglich, zum Beispiel alle, die älter als 30 Tage sind.
- **Sprachen:** Deutsch, Englisch, Spanisch

## Eine Wanderkarte ausrichten

Fehlen lesbare Ortsnamen oder zeigt Norden zur Seite, wähle nach dem Nachzeichnen „Karte ausrichten“. Tippe zwei weit auseinanderliegende Orte an, etwa eine Hütte und eine Wegkreuzung. Gib für jeden Ort zuerst den Breitengrad und dann den Längengrad in Dezimalgrad ein. Du kannst das Paar auch einfügen, etwa `47.1234, 8.5678` oder `47,1234; 8,5678`. Für Süd und West steht ein Minus vor der Zahl.

Mit zwei Punkten kann die App die Lage, Drehung und den Maßstab bestimmen. Mit einem dritten lässt sich prüfen, ob die Punkte zusammenpassen. Tippe auf einen Eintrag in der Liste, um seine Koordinaten zu korrigieren oder den Punkt zu löschen. Vergleiche nach „Übernehmen“ die geschätzte Länge mit der Karte. „Ortsnamen nutzen“ schaltet zurück zur automatischen Suche. Die App speichert die Referenzpunkte mit der gefundenen Route. Beim Drehen der Seite drehen sich alle Markierungen mit, die geografischen Koordinaten bleiben gleich.

Unter „Weghinweise“ findest du die höchste eingetragene [SAC-Schwierigkeit](https://wiki.openstreetmap.org/wiki/Key:sac_scale) von T1 bis T6. Nummern verbinden Abschnitte ab T2, Klettersteige und Zugangsbeschränkungen mit den Entfernungen ab dem Start. Die Karte zeigt die Schwierigkeit in Orange, Einschränkungen rot gestrichelt und unbekannte Abschnitte in Magenta. Die GPX-Datei enthält dieselben Nummern als Wegpunkte und in der Trackbeschreibung. Bei älteren Routen kannst du über „Route bearbeiten“ erneut suchen.

## Was braucht Internet?

Aufnehmen und Lesen laufen auf dem Gerät. Das Sprachmodell [Gemma 4 E2B](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm) für „Genau lesen“, Zusammenfassungen, Fragen und „Genauer suchen“ bei Terminen wird einmal geladen (2,5 GB, nur über WLAN). Die App prüft die Datei vor der Installation. Bei „Genau lesen“ lässt sie bereits korrigierte Seiten aus, sofern du diese nicht ausdrücklich auswählst. Bleibt die Antwort leer, bleibt der bisherige Text erhalten.

Das Nachzeichnen und das manuelle Ausrichten einer Wanderkarte gehen offline, mit geladenen Wanderkarten auch die Suche nach der Route. Die Karten lädst du unter „Einstellungen“ → „Wanderkarten“, je nach Gebiet sind das 2 bis 70 MB. Sie kommen aus den Releases von [slopscanner-maps](https://github.com/frankhildebrandt/slopscanner-maps) und erscheinen dort jeden Monat neu. Auch aktualisiert wird nur, wenn du darauf tippst. „Route suchen“ sieht in allen geladenen Karten nach, schickt nichts und zählt nicht zum Tageslimit.

Ist keine Karte geladen oder steht die Route in keiner davon, kann die App im Netz suchen. Erst „Route im Netz suchen“ startet die Abfrage. Das Foto und die eingegebenen Referenzpunkte bleiben auf dem Gerät. Beide Sucharten teilen sich das Limit von fünf Suchen am Tag.

- Nur die automatische Suche benötigt mindestens drei verschiedene lesbare Ortsnamen. Sie schickt bis zu 20 kurze Texte rund um die Route, die wie Ortsnamen aussehen, an [Nominatim](https://nominatim.openstreetmap.org), höchstens einen pro Sekunde. Eine manuell ausgerichtete Karte überspringt diesen Schritt.
- An [Overpass bei Private.coffee](https://overpass.private.coffee) gehen bei beiden Sucharten die gerundeten Grenzen des Gebiets um die Route. Ist der Server ausgelastet, fragt die App stattdessen einmal bei [overpass-api.de](https://overpass-api.de) vom FOSSGIS e. V. nach.
- Von GitHub kommt vorher [route-services.properties](route-services.properties) aus `main`. Damit lassen sich die Dienste ohne neue Version austauschen. Fehlt die Datei oder steht dort keine gültige `https`-Adresse, bleiben die eingebauten.

Auch für die Erinnerung in Hotelnähe sucht die App bei Nominatim, wo das Haus steht. Beim Tippen auf „In Hotelnähe erinnern“ wird der Text aus dem Feld darüber gesucht. Prüfe ihn vorher. Erkennt die App darin eine PIN aus dem Scan oder eine als PIN beschriftete Zahl, hält sie die Suche vor der ersten Verbindung an. Das kann auch passieren, wenn die Postleitzahl mit der PIN übereinstimmt. Für die Ortssuche kommt auch hier `route-services.properties` von GitHub.

Ob du in der Nähe bist, stellt das System fest. Auf Android machen das die Google-Play-Dienste, und sie brauchen dafür die „Standortgenauigkeit“ von Google. Ist sie aus, fragt Android danach. Mit „Ich bin gerade hier“ merkt sich die App deinen Standort als Ort des Hotels, ganz ohne Ortssuche. Er bleibt auf dem Gerät, bis du die Erinnerung ausschaltest oder den Scan löschst.

Als User-Agent schickt die App ihren Namen und die Adresse dieses Repos, damit die Betreiber sich melden können. Jede GPX-Datei nennt OpenStreetMap und die [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/) als Quelle der Wegedaten.

Die Apps schließen den Ordner mit den Scans und das Sprachmodell von der automatischen Sicherung aus. Auf Android gilt das auch für die direkte Geräteübertragung. Exportiere vor einem Gerätewechsel die Dokumente, die du behalten möchtest.

## Bauen

### Android

Voraussetzungen: JDK 17 und Android SDK. Die App läuft ab Android 12 auf 64-Bit-ARM-Geräten.

```sh
./gradlew :core:testAndroidHostTest :app:testDebugUnitTest :app:assembleDebug
./gradlew installRelease   # auf dem angeschlossenen Gerät installieren
```

[android.yml](.github/workflows/android.yml) testet und baut die App bei jedem Pull Request und auf `main`. Vor einer neuen Version steigen die Versionsnummern in [build.gradle.kts](app/build.gradle.kts) und [project.yml](ios/project.yml). `versionCode` und `CURRENT_PROJECT_VERSION` müssen größer sein als bei jedem früheren Build. Sind sie in `main`, entsteht die Version aus einem Tag:

```sh
git tag v0.7.0 && git push origin v0.7.0
```

Daraus baut GitHub die signierte APK und legt ein Release als Entwurf an. Text ergänzen, veröffentlichen, danach die [Website](#website) anpassen. Sie erscheint gleich nach dem Mergen, deshalb kommt sie erst dran, wenn es die APK zum Herunterladen gibt. Der Schlüssel liegt im Secret `ANDROID_KEYSTORE_BASE64`. Es ist der Debug-Schlüssel, mit dem alle Versionen signiert sind. Mit einem anderen ließe sich die App nicht mehr aktualisieren.

### iOS

Voraussetzungen: Xcode 27, JDK 17, Android SDK (Gradle braucht es für den gemeinsamen Kern) und zwei Werkzeuge. Die App läuft ab iOS 26, also ab iPhone 11.

```sh
brew install xcodegen git-lfs && git lfs install
cd ios && xcodegen            # erzeugt Slopscanner.xcodeproj
open Slopscanner.xcodeproj    # Team unter „Signing“ wählen, dann starten
```

Das Team brauchen die beiden Targets `Slopscanner` und `ShareExtension`. Sie tauschen Dateien über die App Group `group.io.hildebrandt.slopscanner` aus. Fehlt sie einer der beiden App-IDs im Entwicklerkonto, lässt sich die App nicht für ein echtes iPhone signieren.

Die Tests aus dem Stammverzeichnis starten. Für den zweiten Schritt einen installierten Simulator aus der Liste von `-showdestinations` wählen. Wenn Xcode den Metal-Compiler vermisst, lädt `xcodebuild -downloadComponent MetalToolchain` ihn nach.

```sh
./gradlew :core:iosSimulatorArm64Test   # Tests des Kerns
cd ios && xcodegen
xcodebuild -project Slopscanner.xcodeproj -scheme Slopscanner -showdestinations
xcodebuild test -project Slopscanner.xcodeproj -scheme Slopscanner \
    -destination 'platform=iOS Simulator,name=iPhone 17 Pro'   # Beispiel für die App
```

Der Simulator hat keine Kamera. Dort kommen Seiten aus der Galerie.

Zum Benutzen und Weitergeben ist immer der Release-Build gedacht. Der Debug-Build braucht für dieselbe Seite mehr als doppelt so lange.

## Aufbau

Zwei Oberflächen teilen sich einen Kern. **Änderungen gehören in beide Apps.** [AGENTS.md](AGENTS.md) zeigt, welche Teile sich entsprechen und welche Unterschiede gewollt sind.

| Ordner | Aufgabe |
| --- | --- |
| `core` | Alles, was Daten erzeugt, in Kotlin Multiplatform |
| `app` | Android-Oberfläche mit Jetpack Compose |
| `ios` | iPhone-Oberfläche mit SwiftUI |

Der Kern besteht aus diesen Paketen:

| Paket | Aufgabe |
| --- | --- |
| `capture` | Beim Aufnehmen zum besten Foto anleiten und entscheiden, wann ausgelöst wird |
| `page` | Seite im Foto finden, Doppelseiten teilen, Begradigen, Licht ausgleichen, Papier- und Buchformate |
| `recognition` | Zuschnitt, Texterkennung mit ML Kit oder Vision, Layout, Seitenzahlen und Hervorhebungen |
| `document` | Markdown als gemeinsames Format, Umwandlung in HTML, Word und PDF |
| `finding` | Telefonnummern, Adressen und anderes finden, womit man direkt etwas tun kann |
| `event` | Termine mit Tag, Uhrzeit und Ort finden und die Funde des Sprachmodells am Text prüfen |
| `contact` | Aus dem Text oder QR-Code einer Visitenkarte einen Kontakt machen |
| `stay` | Zugangskarten von Hotels verstehen und in ihrer Nähe an die PIN erinnern |
| `route` | Route auf einer Wanderkarte verfolgen, auf der Erde wiederfinden und als GPX schreiben |
| `summary` | Texte jeder Länge mit dem Sprachmodell zusammenfassen und Fragen dazu beantworten |
| `rebuild` | Seiten neu setzen: Schrift, Linien und Bilder erkennen und platzieren |
| `storage` | Neue Seiten aufnehmen, gespeicherte Scans mit einem Ordner je Dokument |
| `session` | Ein offenes Dokument lesen, vergleichen und ändern |
| `export` | Formate der exportierten Dateien |

## Grenzen

- Ein Foto verrät nicht, wie groß ein Blatt ist. Das Format wird aus dem Seitenverhältnis und der Schriftgröße geschätzt und lässt sich mit einem Tipp ändern.
- Android druckt nur auf Standardgrößen. Das neu formatierte PDF eines Buchs ist dort A5 oder B5, auf dem iPhone so groß wie das Buch.
- Eine Doppelseite wird am Schatten im Falz oder an aufeinanderfolgenden Seitenzahlen erkannt. Der Falz darf schräg liegen, die Seiten werden beim Trennen gerade gedreht. Fehlt beides, bleibt sie eine Seite und lässt sich auf der geöffneten Seite von Hand trennen: Die App schlägt eine Linie vor, die sich an beiden Enden verschieben lässt.
- Die Richtung von Handschrift ist nicht sicher zu erkennen. Solche Seiten dreht man über das Menü der Seite.
- Der Name eines Belegs stammt aus dem erkannten Text. Ist das Datum nicht lesbar, wird die Überschrift genommen.
- Ein Buch wird an gedruckten Seitenzahlen ab 10 erkannt, ein Rezept an mindestens drei Zutaten mit Menge, ein Einkaufszettel an mindestens drei bekannten Waren ohne Preis.
- Andere Tags erkennt die App an festen Begriffen auf der ersten Seite. Steht dort keiner davon oder ist er falsch gelesen, setzt man den Tag von Hand. Danach ändert die App die Tags dieses Dokuments nicht mehr.
- Eine Anschrift wird nur gefunden, wenn auf Straße und Hausnummer gleich Postleitzahl und Ort folgen. Faxnummern werden ausgelassen. Ein verlesenes Bankkonto fällt durch seine Prüfziffern auf und fehlt dann.
- Eine PIN braucht eine Beschriftung wie „PIN“, „Türcode“ oder „Door code“ davor oder darüber und hat vier bis acht Ziffern, dazu höchstens `#` oder `*`. Vergleiche sie mit dem Foto, denn einen Lesefehler kann die App nicht erkennen. Wer den Text korrigiert, ändert damit auch die Mitteilung.
- Steht kein Datum auf der Karte, beginnt der Aufenthalt am Tag des Scans. Ohne Abreisetag endet die Erinnerung nach 14 Tagen. `03/04/2026` gilt als 3. April.
- Die Mitteilung kommt beim Ankommen, etwa ab 200 Metern, und manchmal ein paar Minuten später. Wer beim Einschalten schon am Hotel ist, bekommt sie erst bei der nächsten Rückkehr. „Ich bin gerade hier“ geht nur, wenn der Standort auf 200 Meter genau bekannt ist. Ist der Standort ausgeschaltet, kommt keine. Auf dem iPhone endet eine Erinnerung erst, wenn die App nach dem Aufenthalt einmal geöffnet wurde. Android braucht dafür die Google-Play-Dienste und die Erlaubnis, den Standort immer zu nutzen.
- Termine zeigt die App nur, wenn sie nach dem Scan liegen. Fehlt das Jahr, nimmt sie das nächste passende. Vergleiche Tag und Uhrzeit mit dem Foto, bevor du speicherst. Vom Sprachmodell übernimmt sie nur Tage, die auch im Text stehen. Bei Uhrzeiten prüft sie nur, ob die Stunde irgendwo vorkommt.
- Eine Visitenkarte wird daran erkannt, dass außer Kontaktdaten kaum etwas darauf steht und eine E-Mail-Adresse oder Website dabei ist. Bei anderen setzt man den Tag „Visitenkarte“ von Hand. Name, Firma und Position können vertauscht sein oder fehlen, vor allem ohne persönliche E-Mail-Adresse. Vor dem Speichern lässt sich alles ändern.
- Beim Ergänzen eines Kontakts kommen alle Angaben der Karte dazu. Veraltete löscht man selbst, und was schon im Kontakt stand, kann danach doppelt dort stehen.
- QR-Codes werden im ganzen Foto gesucht, also auch neben der Seite. Auch sehr kleine werden gelesen, solange ein Punkt des Codes im Foto etwa zwei Pixel breit und scharf ist. In älteren Scans ohne Treffer sucht die App beim nächsten Öffnen noch einmal.
- Nicht jeder Lesefehler wird gelb markiert, und manches Markierte ist richtig. Ist sehr viel unsicher, bietet die App stattdessen „Genau lesen“ an. Dessen Text hat keine Markierungen. Ältere Scans bekommen sie erst mit „Neu verarbeiten“.
- Unsaubere Handschrift wird nicht fehlerfrei gelesen. Vergleiche den Text mit dem Foto.
- Eine Zusammenfassung oder Antwort kann Fehler enthalten oder Wichtiges auslassen. Das Modell kennt nur den erkannten Text, nicht das Foto. Lange Dokumente liest es in Teilen, das dauert entsprechend länger. Rechnen kann es nicht zuverlässig, und für lange Ergebnisse, etwa die Übersetzung vieler Seiten, reicht sein Platz nicht.
- Beide Sucharten setzen einen gleichmäßigen Maßstab voraus. Bei der automatischen Zuordnung muss Norden ungefähr oben im Bild liegen, mit weniger als 15 Grad Abweichung. Bei manueller Ausrichtung können zwei falsch eingegebene Punkte plausibel aussehen. Ein dritter Punkt hilft, das zu erkennen. Die App kann perspektivische Verzerrungen einer schräg fotografierten Karte damit nicht ausgleichen.
- Zwei benachbarte Wege können verwechselt werden. Ein Kreis markiert eine Lücke, auch wenn sich zwei Wege im Bild ohne Verbindung kreuzen. Die App rekonstruiert die eingezeichnete Route samt gesperrten Abschnitten und berechnet keine Umgehung.
- Weghinweise zeigen den Stand der Abfrage. [Zugangsregeln](https://wiki.openstreetmap.org/wiki/Key:access), [Bedingungen](https://wiki.openstreetmap.org/wiki/Conditional_restrictions), Schwierigkeitsgrade und Sperrungen können fehlen oder veraltet sein. Bedingungen stehen im Wortlaut von OpenStreetMap. Die App wertet Wetter, Öffnungszeiten und Jahreszeiten nicht live aus. Prüfe vor der Tour die aktuellen örtlichen Hinweise.
- Der Nachbau übernimmt Lesefehler. Bei sehr kleinem oder unscharfem Druck ist der Scan die bessere Wahl. Er nutzt die ähnlichste von fünf Schriften, nicht genau die des Originals. Für neuen Text ist nur so viel Platz wie auf dem Papier, längere Einfügungen überdecken sich.
- Wurde ein Text mit Version 0.6.0 oder älter geändert, steht das Gelöschte weiter im Nachbau, bis die Seite neu gelesen wird.
- Ein Whiteboard an einer weißen Wand wird nur an seinem Rahmen erkannt, eine Tafel nur, wenn etwas darauf steht und sie sich von der Wand abhebt. Sonst bleibt das ganze Foto, oder der Zuschnitt richtet sich nach der Schrift. Ausprobiert ist das bisher nur mit gemalten Tafeln.
- Dunkle Seiten mit heller Schrift werden wie eine Tafel behandelt und damit auch hell. Kräftig farbige bleiben, wie sie sind.
- Von selbst löst die Kamera nur aus, wenn alle Ränder der Seite zu sehen sind und sich vom Tisch abheben. Weißes Papier auf weißem oder sehr hellgrauem Tisch oder eine einzelne Seite aus einem offenen Buch nimmst du mit dem Auslöser auf.
- Manche Kameras stellen aus der Nähe nicht scharf. Kleine Belege füllen dann das Bild nicht, und sehr kleine nimmst du mit dem Auslöser auf.
- Fett und kursiv werden nur in gedrucktem Text erkannt.

## Website

Die [Website](https://frankhildebrandt.github.io/slopscanner/) mit Anleitung, Versionen und Download liegt in [site](site) und ist mit [Astro](https://astro.build) gebaut. Voraussetzung ist Node.js ab 22.23.4.

```sh
cd site
npm ci
npm run dev                   # Vorschau mit automatischem Neuladen
npm run check && npm run build
```

- Anleitung: eine Markdown-Datei je Thema in `src/content/docs`
- Versionen: eine Markdown-Datei je Version in `src/content/releases`
- Download: Version, Datei, Größe und Prüfsumme in `src/data/downloads.ts`

Nach einem Push auf `main` veröffentlicht [site.yml](.github/workflows/site.yml) die Website auf GitHub Pages.

## Entwürfe

Die Boards in [docs/design](docs/design) zeigen, wohin sich die Oberfläche entwickelt. Sie sind mit einem Bildmodell entstanden und kein genaues Abbild der App.

## Lizenz

[MIT](LICENSE). Das Sprachmodell Gemma 4 E2B gehört nicht zum Repo und steht unter Apache 2.0.

Die mitgelieferten Schriften Liberation, Carlito und Gelasio stehen unter der [SIL Open Font License](https://openfontlicense.org). Die Lizenztexte liegen in [assets/fonts](app/src/main/assets/fonts).

Created in [T3 Code](https://t3.codes).
