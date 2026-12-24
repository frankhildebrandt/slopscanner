---
title: Installieren
description: So kommt Slopscanner auf dein Android-Gerät, auch wenn die App nicht im Play Store steht.
order: 1
---

Slopscanner gibt es als APK-Datei zum Herunterladen, nicht im Play Store. Deshalb musst du Android einmal erlauben, die App zu installieren.

## Was du brauchst

- Android 12 oder neuer
- ein Gerät mit 64-Bit-ARM-Prozessor
- für „Genau lesen“ zusätzlich 2,5 GB freien Speicher und WLAN

> Bisher wurde die App nur im Emulator getestet. Wenn auf deinem Gerät etwas nicht geht, [melde es auf GitHub](https://github.com/frankhildebrandt/slopscanner/issues).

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
shasum -a 256 slopscanner-0.5.0.apk        # macOS und Linux
Get-FileHash slopscanner-0.5.0.apk         # Windows PowerShell
```

## Auf eine neue Version aktualisieren

Lade die neue APK und öffne sie. Sie wird über die alte installiert, auch von 0.1.0 auf 0.5.0. Lösche die alte App nicht vorher, denn mit ihr verschwinden auch deine Scans.

## Die Sprache ändern

Slopscanner spricht Deutsch, Englisch und Spanisch und richtet sich nach deinem System. Ab Android 13 kannst du auf der Startseite oben rechts auf „Sprache“ tippen und für die App eine eigene wählen.
