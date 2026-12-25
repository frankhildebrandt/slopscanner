---
title: Route aus einer Wanderkarte
description: Aus der eingezeichneten Route auf einer fotografierten Wanderkarte eine GPX-Datei machen.
order: 10
---

Auf einer Wanderkarte, in einem Wanderführer oder auf einer Infotafel ist eine Route eingezeichnet. Slopscanner macht daraus eine GPX-Datei, die du in deiner Wander-App öffnest.

> Diese Funktion ist experimentell. Auf Android liest die App manche Ortsnamen falsch. Bei einer von vier Testkarten war die Route dort deshalb in Teilen falsch, und die App hat „unsicher“ gemeldet.

## So geht es

1. Scanne die Karte und öffne die Seite.
2. Wähle im Menü der Seite „Route erkennen“.
3. Tippe auf den Start, dann auf ein paar Stellen der Linie und zuletzt auf das Ziel. Mit zwei Fingern vergrößerst du die Karte und triffst besser.
4. Prüfe die blaue Linie. Nimmt sie eine Abkürzung, nimm den letzten Tipp zurück und tippe in kürzeren Abständen.
5. Tippe auf „Route im Netz suchen“. Das dauert meist unter einer halben Minute.
6. Vergleiche das Ergebnis mit der Karte und tippe auf „GPX teilen“.

Bei einem Rundweg tippst du zum Schluss wieder auf den Start. Die Route wird nicht mit dem Scan gespeichert, teile sie also, bevor du sie schließt.

Die gefundene Route bleibt bei der Seite gespeichert. Wählst du dort wieder „Route erkennen“, siehst du sie sofort und kannst sie auch ohne Internet teilen. Eine neue Suche ersetzt sie, und mit der Seite wird sie gelöscht. Auch „Neu verarbeiten“ entfernt sie.

## Was das Ergebnis bedeutet

- **„passt zu den Wegen“**: Die Linie folgt fast überall bekannten Wegen. Das heißt nicht, dass sie stimmt. Ein Weg direkt neben dem richtigen wird leicht verwechselt.
- **„unsicher“**: Die Linie passt nur teilweise zu bekannten Wegen. Du kannst sie trotzdem teilen, solltest sie aber genau prüfen.
- **Gestrichelte Stellen in Magenta**: Dort ist kein passender Weg bekannt. Die Route folgt an diesen Stellen deiner Linie von der Karte und ist ungenauer.

In der GPX-Datei ist jede dieser Stellen ein eigener Abschnitt und beginnt mit dem Wegpunkt „Kein bekannter Weg“. So siehst du sie auch in deiner Wander-App.

> Die Route kann falsch oder unvollständig sein. Verlass dich unterwegs nicht allein darauf und beachte Wegweiser, Sperrungen und Wetter.

## Was wird verschickt?

Bis du auf „Route im Netz suchen“ tippst, nichts. Danach geht das hinaus:

| Was | An wen | Wozu |
| --- | --- | --- |
| Bis zu 20 kurze Texte rund um die Route, die wie Ortsnamen aussehen | Nominatim (nominatim.openstreetmap.org) | findet heraus, wo die Karte liegt |
| Die Grenzen des Gebiets um die Route | Overpass bei Private.coffee (overpass.private.coffee) | liefert die Wege in diesem Gebiet |
| Der Abruf einer kleinen Datei, ohne Angaben zu deiner Karte | GitHub | nennt die Adressen der beiden Dienste, falls sie sich einmal ändern |

**Das Foto wird nie verschickt**, auch deine Tipps und die Linie nicht. Zahlen, lange Sätze, E-Mail-Adressen, Telefonnummern und Websites lässt die App weg. Wie bei jeder Verbindung sehen die Dienste deine IP-Adresse und dass die Anfrage von Slopscanner kommt. Dazu schickt die App die Adresse dieses Projekts bei GitHub, damit die Betreiber sich bei Problemen melden können. Was sie speichern, steht in den Datenschutzerklärungen von [Nominatim](https://osmfoundation.org/wiki/Privacy_Policy) und [Private.coffee](https://overpass.private.coffee/#privacy).

Antworten merkt sich die App auf deinem Gerät, damit sie dasselbe nicht zweimal fragt.

## Wenn es nicht klappt

- **„Rund um die Route sind keine Ortsnamen lesbar.“** Fotografiere die Karte näher oder schärfer. Mindestens drei Orte, Gipfel oder Hütten müssen lesbar sein.
- **„Aus den Namen auf der Karte geht nicht klar genug hervor, wo sie liegt.“** Nimm mehr von der Karte auf. Gezeichnete Übersichten ohne festen Maßstab gehen nicht.
- **„Die Karte zeigt ein zu großes Gebiet.“** Suche die Route in kürzeren Abschnitten.
- **„Heute hast du schon 5 Routen gesucht.“** Mehr als 5 Suchen am Tag gehen nicht, damit die kostenlosen Dienste nicht überlastet werden. Es zählt jede Suche, auf die ein Dienst geantwortet hat, auch wenn sie nichts gefunden hat. Ab Mitternacht geht es weiter.
- **„Der Dienst ist gerade ausgelastet.“** Die Dienste sind kostenlos und werden von Freiwilligen betrieben. Versuche es in ein paar Minuten noch einmal.

## Quelle und Rechte

Die Wegedaten kommen von [OpenStreetMap](https://www.openstreetmap.org/copyright) und stehen unter der Lizenz [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Diese Quellenangabe schreibt Slopscanner in jede GPX-Datei. Lass sie dort bitte stehen.

Die Karte selbst kann urheberrechtlich geschützt sein. Nutze die Route deshalb nur für dich.
