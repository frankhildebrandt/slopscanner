---
title: Route aus einer Wanderkarte
description: Aus der eingezeichneten Route auf einer fotografierten Wanderkarte eine GPX-Datei machen.
order: 12
---

Auf einer Wanderkarte, in einem Wanderführer oder auf einer Infotafel ist eine Route eingezeichnet. Slopscanner macht daraus eine GPX-Datei, die du in deiner Wander-App öffnest.

> Diese Funktion ist experimentell. Auf Android liest die App manche Ortsnamen falsch. Dann findet sie die Karte nicht oder die Route ist in Teilen falsch.

## So geht es

1. Scanne die Karte und öffne die Seite.
2. Wähle im Menü der Seite „Route erkennen“.
3. Tippe auf den Start, dann auf ein paar Stellen der Linie und zuletzt auf das Ziel. Mit zwei Fingern vergrößerst du die Karte und triffst besser.
4. Prüfe die blaue Linie. Nimmt sie eine Abkürzung, nimm den letzten Tipp zurück und tippe in kürzeren Abständen.
5. Tippe auf „Route im Netz suchen“ oder, wenn du Wanderkarten geladen hast, auf „Route suchen“. Das dauert meist unter einer halben Minute.
6. Vergleiche das Ergebnis mit der Karte und tippe auf „GPX teilen“.

Bei einem Rundweg tippst du zum Schluss wieder auf den Start.

Die gefundene Route bleibt bei der Seite gespeichert. In der Übersicht des Dokuments steht sie als eigener Punkt „Route“ mit Länge und Einschätzung. Ein Tipp öffnet sie sofort, auch ohne Internet, und du kannst sie dort teilen. Eine neue Suche ersetzt sie, und mit der Seite wird sie gelöscht. Auch „Neu verarbeiten“ entfernt sie. Drehst du die Seite, dreht sich die Route mit.

## Routen ohne Internet finden

In den Bergen gibt es oft kein Netz. Lade deshalb vorher die Gebiete, in denen du wanderst:

1. Öffne auf der Startseite die Einstellungen und tippe auf „Wanderkarten“.
2. Tippe neben einem Gebiet auf „Karte laden“. Es gibt Österreich, Belgien, Luxemburg, die Niederlande, die Schweiz und jedes deutsche Bundesland, je nach Größe mit 2 bis 70 MB.

Danach sucht „Route suchen“ zuerst in allen Karten auf deinem Gerät. Dabei wird nichts verschickt, und das Tageslimit zählt nicht. Die Karten enthalten Ortsnamen und Wege mit Schwierigkeit und Sperrungen, aber kein Kartenbild. Jede Karte reicht 15 km in die Nachbarn hinein, damit eine Route nicht an der Grenze endet.

Findet die App dort nichts, kannst du danach im Netz suchen. Passt das Ergebnis nicht, tippe auf „Route bearbeiten“ und suche noch einmal, dann ebenfalls im Netz.

Jeden Monat erscheinen neue Karten. Die App holt sie nicht von selbst: In der Liste steht, von wann deine Daten sind, und dort aktualisierst oder löschst du sie.

## Die Karte selbst ausrichten

Sind weniger als drei Ortsnamen lesbar oder liegt Norden nicht oben, sagst du der App, wo die Karte liegt:

1. Zeichne die Route wie oben nach und tippe auf „Karte ausrichten“.
2. Tippe auf einen Ort, den du kennst, etwa eine Hütte oder eine Wegkreuzung. Gib zuerst den Breitengrad und dann den Längengrad ein, zum Beispiel `47.1234, 8.5678`. Du kannst beides auch einfügen. Für Süd und West steht ein Minus davor.
3. Wiederhole das mit einem zweiten Ort, der möglichst weit weg liegt.
4. Ein dritter Ort ist freiwillig, zeigt aber, ob die Punkte zusammenpassen.
5. Tippe auf „Übernehmen“ und vergleiche die geschätzte Länge mit der Karte. Danach suchst du die Route wie gewohnt.

Einen Punkt berichtigst oder löschst du mit einem Tipp in der Liste. „Ortsnamen nutzen“ schaltet zurück zur automatischen Suche.

Die Karte muss dafür gerade von oben fotografiert sein und überall denselben Maßstab haben.

## Was das Ergebnis bedeutet

- **„passt zu den Wegen“**: Die Linie folgt fast überall bekannten Wegen. Das heißt nicht, dass sie stimmt. Ein Weg direkt neben dem richtigen wird leicht verwechselt.
- **„unsicher“**: Die Linie passt nur teilweise zu bekannten Wegen. Du kannst sie trotzdem teilen, solltest sie aber genau prüfen.
- **Eingekreiste Stellen in Magenta**: Dort ist kein passender Weg bekannt. Die Route folgt an diesen Stellen deiner Linie von der Karte und ist ungenauer.

In der GPX-Datei ist jede dieser Stellen ein eigener Abschnitt und beginnt mit dem Wegpunkt „Kein bekannter Weg“. So siehst du sie auch in deiner Wander-App.

## Weghinweise

Unter „Weghinweise“ steht, was OpenStreetMap über die Wege weiß: die höchste eingetragene Schwierigkeit von T1 bis T6, Klettersteige, Sperrungen und Wege mit eingeschränktem Zugang. Die Nummern findest du auf der Karte und in der GPX-Datei wieder. Orange steht für die Schwierigkeit, rot gestrichelt für eingeschränkten Zugang.

- Die Angaben können fehlen oder veraltet sein. Ob ein Weg gerade gesperrt ist, prüft die App nicht.
- Eine Umgehung berechnet sie nicht. Sie folgt der Route auf deiner Karte.
- Routen, die du mit einer Testversion gefunden hast, haben noch keine Hinweise. Tippe auf „Route bearbeiten“ und suche noch einmal.

> Die Route kann falsch oder unvollständig sein. Verlass dich unterwegs nicht allein darauf und beachte Wegweiser, Sperrungen und Wetter.

## Was wird verschickt?

Bis du auf „Route im Netz suchen“ tippst, nichts. „Route suchen“ mit geladenen Wanderkarten verschickt auch nichts. Bei der Suche im Netz geht das hinaus:

| Was | An wen | Wozu |
| --- | --- | --- |
| Bis zu 20 kurze Texte rund um die Route, die wie Ortsnamen aussehen | Nominatim (nominatim.openstreetmap.org) | findet heraus, wo die Karte liegt. Entfällt, wenn du die Karte selbst ausrichtest |
| Die Grenzen des Gebiets um die Route | Overpass bei Private.coffee (overpass.private.coffee), und nur wenn das ausgelastet ist, beim FOSSGIS e. V. (overpass-api.de) | liefert die Wege in diesem Gebiet |
| Der Abruf einer kleinen Datei, ohne Angaben zu deiner Karte | GitHub | nennt die Adressen der Dienste, falls sie sich einmal ändern |

**Das Foto wird nie verschickt**, auch deine Tipps, die Linie und deine Referenzpunkte nicht. Zahlen, lange Sätze, E-Mail-Adressen, Telefonnummern und Websites lässt die App weg. Wie bei jeder Verbindung sehen die Dienste deine IP-Adresse und dass die Anfrage von Slopscanner kommt. Dazu schickt die App die Adresse dieses Projekts bei GitHub, damit die Betreiber sich bei Problemen melden können. Was sie speichern, steht in den Datenschutzerklärungen von [Nominatim](https://osmfoundation.org/wiki/Privacy_Policy), [Private.coffee](https://overpass.private.coffee/#privacy) und [FOSSGIS](https://www.fossgis.de/datenschutzerklärung/).

Antworten merkt sich die App auf deinem Gerät, damit sie dasselbe nicht zweimal fragt.

Lädst du eine Wanderkarte, kommt sie von GitHub. Dort sieht man wie bei jedem Download deine IP-Adresse und welches Gebiet du lädst.

## Wenn es nicht klappt

- **„Es sind weniger als drei Ortsnamen lesbar.“** Fotografiere die Karte so, dass mindestens drei Namen von Orten, Gipfeln oder Hütten scharf zu sehen sind, oder [richte sie selbst aus](#die-karte-selbst-ausrichten).
- **„Die Ortsnamen reichen nicht aus, um die Karte zuzuordnen.“** Nimm mehr von der Karte auf oder [richte sie selbst aus](#die-karte-selbst-ausrichten). Gezeichnete Übersichten ohne festen Maßstab gehen nicht.
- **„In deinen Wanderkarten wurde die Route nicht gefunden.“** Lade das passende Gebiet in den Einstellungen oder suche im Netz.
- **„Die Karte zeigt ein zu großes Gebiet.“** Suche die Route in kürzeren Abschnitten.
- **„Du hast das Tageslimit von 5 Suchen erreicht.“** Mehr gehen nicht, damit die kostenlosen Dienste nicht überlastet werden. Es zählt jede Suche, auf die ein Dienst geantwortet hat, auch wenn sie nichts gefunden hat. Ab Mitternacht geht es weiter. In [geladenen Wanderkarten](#routen-ohne-internet-finden) suchst du so oft du willst.
- **„Der Dienst ist gerade ausgelastet.“** Die Dienste sind kostenlos und werden von Freiwilligen betrieben. Wiederhole die Suche kurz darauf.

## Quelle und Rechte

Die Wegedaten kommen von [OpenStreetMap](https://www.openstreetmap.org/copyright) und stehen unter der Lizenz [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Diese Quellenangabe schreibt Slopscanner in jede GPX-Datei. Lass sie dort bitte stehen.

Die Karte selbst kann urheberrechtlich geschützt sein. Nutze die Route deshalb nur für dich.
