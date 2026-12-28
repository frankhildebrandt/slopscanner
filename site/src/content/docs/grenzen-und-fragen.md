---
title: Grenzen und Fragen
description: Was Slopscanner nicht kann, was mit deinen Daten passiert und Antworten auf häufige Fragen.
order: 14
---

## Was die App nicht kann

- **Papiergröße messen.** Ein Foto verrät nicht, wie groß ein Blatt ist. Die App schätzt das Format aus Seitenverhältnis und Schriftgröße. Ein Tipp auf das Format ändert es.
- **Jede Handschrift lesen.** Unsaubere Handschrift wird nicht fehlerfrei erkannt. Auch ihre Richtung ist nicht sicher zu erkennen, solche Seiten drehst du über das Menü der Seite.
- **Jede Doppelseite erkennen.** Ohne Schatten im Falz und ohne Seitenzahlen bleibt sie eine Seite. Du kannst sie [von Hand trennen](../buecher/).
- **Jedes Dokument einsortieren.** Was nicht sicher ist, bleibt „Ohne Tag“.
- **Fehlerfrei lesen.** Auch bei gedrucktem Text gehen einzelne Zeichen daneben, vor allem kleine Ziffern in Tabellen. [Vergleiche wichtige Stellen mit dem Foto](../text-pruefen/). „PDF: Scan“ zeigt immer die Seite selbst.
- **Schriften genau nachbauen.** Der Nachbau nutzt die ähnlichste von fünf Schriften und übernimmt Lesefehler.
- **Eine Route sicher erkennen.** Eine [Route aus einer Wanderkarte](../route-aus-wanderkarte/) kann falsch oder unvollständig sein. Vergleiche sie mit der Karte und verlass dich unterwegs nicht allein darauf.
- **Rechnen.** Das Sprachmodell fasst zusammen und beantwortet Fragen, rechnet aber nicht zuverlässig.
- **Beliebige Formate drucken.** Android druckt nur auf Standardgrößen, das iPhone auch in Buchformaten.

## Wohin gehen meine Fotos?

Nirgendwohin. Fotos und Text bleiben auf deinem Gerät, bis du sie selbst teilst oder exportierst. Das Lesen läuft immer auf dem Gerät, auch mit dem Sprachmodell.

Zwei Ausnahmen gibt es beim Text, und nur wenn du sie auslöst. Das Foto wird auch dabei nie verschickt.

- „Route im Netz suchen“ schickt Ortsnamen aus einer Karte und den Bereich um die Route an freie Dienste mit Daten von OpenStreetMap. [Was genau an wen geht](../route-aus-wanderkarte/#was-wird-verschickt)
- „In Hotelnähe erinnern“ schickt Name oder Adresse des Hotels an die Ortssuche von OpenStreetMap, nie die PIN. [Mehr dazu](../hotelkarte/#was-wird-verschickt)

## Wofür braucht die App dann Internet?

Für vier Dinge, die du selbst auslöst:

- das Sprachmodell für „Genau lesen“, Zusammenfassungen, Fragen und „Genauer suchen“ bei Terminen. Es wird einmal geladen (2,5 GB, nur über WLAN).
- [Wanderkarten](../route-aus-wanderkarte/#routen-ohne-internet-finden) in den Einstellungen. Einmal geladen, findest du damit Routen ohne Internet.
- „Route im Netz suchen“ bei einer Wanderkarte. Das braucht jedes Mal Internet und geht höchstens 5-mal am Tag. Eine gefundene Route bleibt danach auch ohne Internet da.
- „In Hotelnähe erinnern“, um das Hotel zu finden. Mit „Ich bin gerade hier“ geht es ohne.

Alles andere geht ohne.

## Werden meine Scans gesichert?

Nein. Die App legt keine Sicherung in der Cloud an. Auch beim Umzug auf ein neues Gerät kommen die Scans nicht mit. Wenn du die App deinstallierst oder das Gerät verlierst, sind sie weg. Exportiere, was du behalten willst.

## Warum brauchen meine Scans so viel Platz?

Die App speichert Fotos ab Werk ohne jeden Verlust. Brauchst du Platz, tippe auf der Startseite auf das Zahnrad. Dort siehst du, wie viel die Dokumente belegen, und kannst:

- **ältere Dokumente komprimieren**, zum Beispiel alle, die älter als 30 Tage sind
- **„Neue Fotos komprimieren“ einschalten**, dann brauchen neue Seiten gleich viel weniger Platz

Beim Komprimieren verlieren die Fotos etwas Qualität, und das lässt sich nicht rückgängig machen. Der Text bleibt, wie er ist.

## Warum steht die App in keinem Store?

Sie ist noch jung. Für Android gibt es sie als APK auf GitHub, getestet wurde sie dort nur im Emulator. Die App für das iPhone lief bisher auf einem einzigen Gerät. Du kannst sie [selbst bauen](../installation/#iphone).

## Was kostet die App?

Nichts. Der Quelltext steht unter der [MIT-Lizenz](https://github.com/frankhildebrandt/slopscanner/blob/main/LICENSE). Das Sprachmodell Gemma 4 E2B gehört nicht dazu und steht unter Apache 2.0.

## Wo melde ich einen Fehler?

In den [Issues auf GitHub](https://github.com/frankhildebrandt/slopscanner/issues). Schreib dazu, welches Gerät und welche Version von Android oder iOS du hast. Die Issues sind öffentlich, lade dort also keine privaten Dokumente hoch.
