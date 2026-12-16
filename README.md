<p align="center"><img src="docs/design/mockup.png" alt="Entwurf der wichtigsten Bildschirme von Quitt" width="720"></p>

# Quitt

Wer schuldet wem was, bis ihr quitt seid. Eine Android-App für ausgelegte Pizzen, geteilte Abos und das Benzingeld vom letzten Wochenende.

> **Stand:** im Aufbau. Das Bild zeigt den Entwurf, nicht die fertige App.

## Was sie können wird

- **Anschreiben** in Sekunden: Betrag tippen, Person aus den Kontakten wählen, fertig.
- **Teilen** mit mehreren, gleichmäßig, nach Anteilen oder mit festen Beträgen, auf den Cent genau.
- **Daueraufträge** für alles, was sich wiederholt: automatisch gebucht oder mit kurzer Rückfrage. (Gebucht wird in der App, Geld überweist sie nicht.)
- **Erinnern** mit fertigem Text und GiroCode, den die Banking-App der anderen scannt.
- **Quitt machen**, ganz oder in Raten.
- Widget, App-Sperre, Sicherung als Datei, Auswertung nach Monat und Kategorie.

**Deine Daten bleiben auf dem Handy.** Quitt hat keine Internet-Berechtigung, kein Konto und keine Werbung.

Einzelheiten: [Anforderungen](docs/spec.md) · [Gestaltung](docs/design.md) · [Aufbau](docs/architecture.md)

## Installieren

Die APK aus dem neuesten [Release](https://github.com/BenjaminBiber/Quitt/releases) laden und öffnen. Android fragt einmal, ob es Apps aus dieser Quelle installieren darf. Voraussetzung ist Android 8 oder neuer.

## Selbst bauen

Nötig sind JDK 17 und das Android-SDK mit Plattform 37.2.

```bash
./gradlew :app:assembleDebug
./gradlew ktlintCheck :core:test :app:testDebugUnitTest :app:lintDebug
```

## Release erstellen

1. Einmalig den Signierschlüssel anlegen: `pwsh scripts/create-signing-key.ps1`. Das Skript erzeugt ihn außerhalb des Repos und hinterlegt die vier Secrets bei GitHub. **Die Datei sichern:** Ohne sie lassen sich installierte Apps nicht mehr aktualisieren.
2. Auf GitHub unter **Actions → Release → Run workflow** den Versionssprung wählen. Die Action testet, signiert, setzt den Tag und veröffentlicht die APK samt Prüfsumme.

## Lizenz

[MIT](LICENSE). Schriften: Fraunces und Source Sans 3 unter der [SIL Open Font License](docs/licenses).
