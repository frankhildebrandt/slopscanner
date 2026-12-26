---
title: Installieren
description: So kommt Slopscanner auf dein Android-Gerät, und was für das iPhone gilt.
order: 1
---

Für Android gibt es Slopscanner als APK-Datei zum Herunterladen, nicht im Play Store. Deshalb musst du Android einmal erlauben, die App zu installieren. Für das iPhone gibt es die App bisher nur [zum Selbstbauen](#iphone).

## Was du brauchst

- Android 12 oder neuer
- ein Gerät mit 64-Bit-ARM-Prozessor
- für „Genau lesen“, Zusammenfassungen und Fragen zusätzlich 2,5 GB freien Speicher und WLAN

> Auf Android wurde die App bisher nur im Emulator getestet. Wenn auf deinem Gerät etwas nicht geht, [melde es auf GitHub](https://github.com/frankhildebrandt/slopscanner/issues).

Die [Erinnerung an die PIN im Hotel](../hotelkarte/) braucht außerdem die Google-Play-Dienste.

## Schritt für Schritt

1. Öffne die [Download-Seite](../../download/) auf deinem Android-Gerät und lade die APK.
2. Tippe auf die geladene Datei, zum Beispiel in der Benachrichtigung oder in der App „Dateien“.
3. Android meldet, dass es Apps aus dieser Quelle nicht installiert. Öffne von dort die Einstellungen und erlaube die Installation aus dieser Quelle. Gemeint ist die App, mit der du die APK öffnest, meist dein Browser.
4. Geh zurück und tippe auf „Installieren“.
5. Nimm die Erlaubnis für deinen Browser danach am besten wieder zurück.

Wie die Einträge genau heißen, hängt vom Hersteller deines Geräts ab.

## Prüfen, ob die Datei echt ist

Auf der [Download-Seite](../../download/) steht zu jeder Version eine SHA-256-Prüfsumme. Am Computer kannst du sie vergleichen:

```sh
shasum -a 256 slopscanner-0.7.0.apk        # macOS und Linux
Get-FileHash slopscanner-0.7.0.apk         # Windows PowerShell
```

## Auf eine neue Version aktualisieren

Lade die neue APK und öffne sie. Sie wird über die alte installiert. Lösche die alte App nicht vorher, denn mit ihr verschwinden auch deine Scans.

## iPhone

Im App Store steht Slopscanner noch nicht. Mit einem Mac und Xcode kannst du die App aber selbst bauen und auf dein iPhone bringen. Wie das geht, steht im [Quelltext auf GitHub](https://github.com/frankhildebrandt/slopscanner#ios). Dein iPhone braucht iOS 26 oder neuer, das gibt es ab dem iPhone 11.

Die Anleitung hier gilt für beide Apps. Wo sich etwas unterscheidet, steht es dabei.

## Die Sprache ändern

Slopscanner spricht Deutsch, Englisch und Spanisch und richtet sich nach deinem System. Willst du für die App eine andere Sprache, tippe auf der Startseite auf das Zahnrad und dann auf „Sprache“. Auf Android geht das ab Version 13.
