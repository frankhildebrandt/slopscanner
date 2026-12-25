---
title: Grenzen und Fragen
description: Was Slopscanner nicht kann, was mit deinen Daten passiert und Antworten auf häufige Fragen.
order: 11
---

## Was die App nicht kann

- **Papiergröße messen.** Ein Foto verrät nicht, wie groß ein Blatt ist. Die App schätzt das Format aus Seitenverhältnis und Schriftgröße. Ein Tipp auf das Format ändert es.
- **Jede Handschrift lesen.** Unsaubere Handschrift wird nicht fehlerfrei erkannt. Auch ihre Richtung ist nicht sicher zu erkennen, solche Seiten drehst du über das Menü der Seite.
- **Jede Doppelseite erkennen.** Ohne Schatten im Falz und ohne Seitenzahlen bleibt sie eine Seite. Du kannst sie [von Hand trennen](../buecher/).
- **Jedes Dokument einsortieren.** Was nicht sicher ist, bleibt „Ohne Tag“.
- **Fehlerfrei lesen.** Auch bei gedrucktem Text gehen einzelne Zeichen daneben, vor allem kleine Ziffern in Tabellen. [Vergleiche wichtige Stellen mit dem Foto](../text-pruefen/). „PDF: Scan“ zeigt immer die Seite selbst.
- **Schriften genau nachbauen.** Der Nachbau nutzt die ähnlichste von fünf Schriften und übernimmt Lesefehler.
- **Eine Route sicher erkennen.** Eine [Route aus einer Wanderkarte](../route-aus-wanderkarte/) kann falsch oder unvollständig sein. Vergleiche sie mit der Karte und verlass dich unterwegs nicht allein darauf.
- **Beliebige Formate drucken.** Android druckt nur auf Standardgrößen.

## Wohin gehen meine Fotos?

Nirgendwohin. Fotos und Text bleiben auf deinem Gerät, bis du sie selbst teilst oder exportierst. Das Lesen läuft immer auf dem Gerät, auch mit dem Sprachmodell.

Eine Ausnahme gibt es beim Text, und nur wenn du sie auslöst: „Route im Netz suchen“ schickt Ortsnamen aus einer Karte an freie Dienste mit Daten von OpenStreetMap. Das Foto wird auch dabei nie verschickt. [Was genau an wen geht](../route-aus-wanderkarte/#was-wird-verschickt)

## Wofür braucht die App dann Internet?

Für zwei Dinge, die je einmal geladen werden:

- das Scanner-Modul der Google-Play-Dienste beim ersten „Scannen“
- das Sprachmodell für „Genau lesen“ (2,5 GB, nur über WLAN)

Willst du beides nicht, importiere Fotos über „Galerie“ und lies ohne Sprachmodell.

Dazu kommt „Route im Netz suchen“. Das braucht bei jeder Suche Internet und verbindet sich erst, wenn du darauf tippst.

## Werden meine Scans gesichert?

Nein. Die App legt keine Sicherung in der Cloud an. Wenn du sie deinstallierst oder das Gerät verlierst, sind auch die Scans weg. Exportiere, was du behalten willst.

## Warum brauchen meine Scans so viel Platz?

Die App speichert Fotos ab Werk ohne jeden Verlust. Brauchst du Platz, tippe auf der Startseite auf das Zahnrad. Dort siehst du, wie viel die Dokumente belegen, und kannst:

- **ältere Dokumente komprimieren**, zum Beispiel alle, die älter als 30 Tage sind
- **„Neue Fotos komprimieren“ einschalten**, dann brauchen neue Seiten gleich viel weniger Platz

Beim Komprimieren verlieren die Fotos etwas Qualität, und das lässt sich nicht rückgängig machen. Der Text bleibt, wie er ist.

## Warum zeigt „Foto“ schon ein zugeschnittenes Bild?

Der Scanner der Google-Play-Dienste liefert bereits zugeschnittene Bilder. Dann erscheint dieses Bild als „Foto“. Beim Import über „Galerie“ siehst du dein ganzes Foto.

## Warum steht die App nicht im Play Store?

Es gibt sie bisher nur als APK auf GitHub. Sie ist noch jung und wurde bisher nur im Emulator getestet.

## Was kostet die App?

Nichts. Der Quelltext steht unter der [MIT-Lizenz](https://github.com/frankhildebrandt/slopscanner/blob/main/LICENSE). Das Sprachmodell Gemma 4 E2B gehört nicht dazu und steht unter Apache 2.0.

## Wo melde ich einen Fehler?

In den [Issues auf GitHub](https://github.com/frankhildebrandt/slopscanner/issues). Schreib dazu, welches Gerät und welche Android-Version du hast. Die Issues sind öffentlich, lade dort also keine privaten Dokumente hoch.
