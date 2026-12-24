<p align="center"><img src="docs/images/readme.png" alt="Vier Bildschirme von Quitt: Übersicht mit Waage, Person, Anschreiben und „Quitt!“" width="860"></p>

# Quitt

Wer schuldet wem was, bis ihr quitt seid. Eine Android-App für ausgelegte Pizzen, geteilte Abos und das Benzingeld vom letzten Wochenende.

## Was sie kann

- **Anschreiben** in Sekunden: Betrag tippen, Person aus den Kontakten wählen oder nur mit Namen anlegen, fertig.
- **Teilen** mit mehreren, gleichmäßig, nach Anteilen oder mit festen Beträgen, auf den Cent genau.
- **Anschaffungen** festhalten, auch aus mehreren Einkäufen, und erst später entscheiden, auf wen du sie aufteilst.
- **Daueraufträge** für alles, was sich wiederholt: automatisch gebucht oder mit kurzer Rückfrage. (Gebucht wird in der App, Geld überweist sie nicht.)
- **Erinnern** mit fertigem Text, PayPal-Link und GiroCode, den die Banking-App der anderen scannt.
- **Quitt machen**, ganz oder in Raten, auch wenn jemand für andere mitzahlt.
- **Auswertung** nach Monat und Kategorie.
- Dazu ein Widget, eine App-Sperre, helles und dunkles Design, eine Sicherung als Datei und ein CSV-Export.

**Deine Daten bleiben auf dem Handy.** Quitt hat keine Internet-Berechtigung, kein Konto und keine Werbung.

Alle Bildschirme: [dunkel](docs/images/board-dark.png) · [hell](docs/images/board-light.png) · [mit Schriftgröße 200 %](docs/images/board-font200.png)

Einzelheiten: [Anforderungen](docs/spec.md) · [Gestaltung](docs/design.md) · [Aufbau](docs/architecture.md)

## Installieren

Die APK aus dem neuesten [Release](https://github.com/BenjaminBiber/Quitt/releases) laden und öffnen. Android fragt einmal, ob es Apps aus dieser Quelle installieren darf. Voraussetzung ist Android 8 oder neuer.

## Selbst bauen

Nötig sind JDK 17 und das Android-SDK mit Plattform 37.2.

```bash
./gradlew :app:assembleDebug
./gradlew ktlintCheck :core:test :app:testDebugUnitTest :app:lintDebug
```

Die Debug-App füllt sich auf Wunsch mit erfundenen Personen und Buchungen: **Einstellungen → Über Quitt**, fünfmal auf die Version tippen. Das geht nur, solange die App leer ist, und fehlt in der Release-App.

Die Bilder oben stammen aus den Tests: `./gradlew :app:recordRoborazziDebug`, danach `pwsh scripts/make-boards.ps1`.

## Release erstellen

1. Einmalig den Signierschlüssel anlegen: `pwsh scripts/create-signing-key.ps1`. Das Skript erzeugt ihn außerhalb des Repos und hinterlegt die vier Secrets bei GitHub. **Die Datei sichern:** Ohne sie lassen sich installierte Apps nicht mehr aktualisieren.
2. Auf GitHub unter **Actions → Release → Run workflow** den Versionssprung wählen. Die Action testet, signiert, setzt den Tag und veröffentlicht die APK samt Prüfsumme.

## Lizenz

[MIT](LICENSE). Schriften: Fraunces und Source Sans 3 unter der [SIL Open Font License](docs/licenses).
