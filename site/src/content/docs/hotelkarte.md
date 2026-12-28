---
title: An die PIN im Hotel erinnern
description: Die PIN einer Zugangskarte als Mitteilung bekommen, sobald du am Hotel ankommst.
order: 11
---

Auf Karten von Hotels und Ferienwohnungen steht oft eine PIN für die Tür. Slopscanner zeigt sie dir auf Wunsch als Mitteilung, sobald du dort ankommst, auch wenn die App geschlossen ist.

> Die Ankunft ist bisher nur im Android-Emulator ausprobiert, noch nicht mit einem echten Gerät unterwegs. Verlass dich nicht allein darauf. Die PIN steht auch im Dokument unter „Gefundene Daten“.

## So geht es

1. Scanne die Karte und tippe im Dokument auf „Gefundene Daten“. Ganz oben stehen das Haus und die Tage des Aufenthalts.
2. Vergleiche die PIN mit dem Foto. Einen Lesefehler kann die App nicht erkennen.
3. Prüfe das Feld „Hotel mit Ort oder Adresse“ und berichtige es, falls nötig.
4. Tippe auf „In Hotelnähe erinnern“ und erlaube Mitteilungen und den genauen Standort. Auf Android muss der Standort „Immer“ erlaubt sein.

Steht weder Name noch Adresse auf der Karte, tippe im Hotel auf „Ich bin gerade hier“. Dann merkt sich die App den Ort.

Mit „Nicht mehr erinnern“ schaltest du die Mitteilung wieder aus.

## Was in der Mitteilung steht

Hotel, PIN und Datum. Je nach Einstellung sind sie auch auf dem Sperrbildschirm zu sehen. Die Zimmernummer steht deshalb nicht dabei. Ein Tipp öffnet den Scan.

## Was wird verschickt?

„In Hotelnähe erinnern“ schickt den Text aus dem Feld an die Ortssuche Nominatim (nominatim.openstreetmap.org). Erkennt die App darin eine PIN, sendet sie nichts und bittet dich, sie zu entfernen. Vorher ruft sie bei GitHub eine kleine Datei mit der Adresse des Dienstes ab. Beide sehen dabei deine IP-Adresse.

„Ich bin gerade hier“ sucht nichts im Netz. Der Ort bleibt auf deinem Gerät, bis du die Erinnerung ausschaltest oder den Scan löschst.

Ob du in der Nähe bist, stellt das System fest. Auf Android machen das die Google-Play-Dienste. Ohne sie gibt es dort keine Erinnerung.

## Gut zu wissen

- **Wann sie kommt:** etwa ab 200 Metern, manchmal ein paar Minuten später. Bist du beim Einschalten schon am Hotel, kommt sie erst bei der nächsten Rückkehr.
- **Wie lange:** bis zur Abreise. Steht kein Abreisetag auf der Karte, endet sie nach 14 Tagen. Auf dem iPhone endet sie erst, wenn du die App nach dem Aufenthalt einmal öffnest.
- **Welche PINs:** vier bis acht Ziffern, wenn davor oder darüber zum Beispiel „PIN“, „Türcode“ oder „Door code“ steht.
- **Datum:** `03/04/2026` liest die App als 3. April. Steht keins auf der Karte, beginnt der Aufenthalt am Tag des Scans.
