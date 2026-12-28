---
title: Handschrift genau lesen
description: Mit „Genau lesen“ liest ein Sprachmodell auf deinem Gerät Handschrift und schwierige Seiten.
order: 8
---

Gedruckten Text liest die App ohne Sprachmodell. Für Handschrift und schwer lesbare Seiten gibt es „Genau lesen“. Dahinter steckt das Sprachmodell Gemma 4 E2B. Es läuft auf deinem Gerät, deine Seiten werden dafür nirgendwohin geschickt. Es schreibt auch [Zusammenfassungen, beantwortet Fragen](../daten-und-zusammenfassung/) und sucht genauer nach [Terminen](../kontakte-und-termine/).

> Ausprobiert ist „Genau lesen“ bisher auf einem iPhone 13. Auf Android lief es noch auf keinem Gerät, denn der Emulator kann das Modell nicht ausführen.

## Das Modell einmal laden

1. Öffne eine Seite und tippe unten auf „Genau lesen“.
2. Tippe auf „Modell laden“. Der Download ist 2,5 GB groß und läuft nur über WLAN.
3. Du kannst die App solange weiter benutzen oder schließen. Ohne WLAN wartet der Download.
4. Danach prüft die App die Datei. Sobald „Das Modell ist bereit.“ erscheint, tippe auf „Jetzt genau lesen“.

Das Modell gehört nicht zur App und steht unter der Lizenz Apache 2.0. Es wird von [Hugging Face](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm) geladen. Danach brauchst du dafür kein Internet mehr.

## Eine Seite genau lesen

1. Öffne die Seite und tippe auf „Genau lesen“.
2. Eine Linie auf dem Foto zeigt, wie weit das Modell ist. Darunter erscheint der Text. Das dauert länger als das normale Lesen. Mit „Abbrechen“ hörst du auf.
3. Vergleiche das Ergebnis mit dem Foto. Ist es schlechter als vorher, tippe auf „Rückgängig“.

Erkennt die App Handschrift, schlägt sie „Genau lesen“ selbst vor. Ist das Modell schon geladen, liest sie neue handschriftliche Seiten von sich aus damit. Seiten, die du schon berichtigt hast, lässt sie aus, außer du wählst sie selbst.

## Was du erwarten kannst

- Unsaubere Handschrift wird nicht fehlerfrei gelesen. [Vergleiche den Text mit dem Foto](../text-pruefen/), vor allem Mengen und Zahlen.
- Fett und kursiv werden nur in gedrucktem Text erkannt.
- Erscheint „Eine Seite war zu lang, am Ende fehlt Text“, dann scanne die Seite in zwei Teilen.
