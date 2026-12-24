# Gestaltung

![Bildvorlage](design/mockup.png)

Quelle: [design/mockup.html](design/mockup.html), neu rendern mit `design/render.ps1`. Das Mockup zeigt Aussehen, Abstände und Ton; bei Widerspruch gilt `spec.md`. Wie die App heute aussieht, zeigen die Tafeln [dunkel](images/board-dark.png), [hell](images/board-light.png) und [mit Schriftgröße 200 %](images/board-font200.png).

## Idee

Der Name ist ein Wortspiel: **Quitt** und **Quitte**. Auf einer Marktwaage liegen links die Quitte (was du bekommst) und rechts die Pflaume (was du schuldest). Wer quitt ist, bringt die Waage ins Lot. Beträge sehen aus wie auf einem Preisschild am Marktstand.

Die Waage ist das eine auffällige Element. Alles andere bleibt ruhig: keine Verläufe, keine Schatten, keine Karten um jede Zeile.

## Farben

Definiert in `ui/theme/Color.kt`, nirgends sonst Hex-Werte. Ausnahme sind Ressourcen, die das System ohne die App lädt: Startbildschirm-Symbol, Fensterhintergrund und Kurzbefehl (`colors.xml`, `colors_widget.xml`).

| Rolle | Zugriff | Verwendung |
|---|---|---|
| Quitte | `colorScheme.primary`, `balanceColors.incoming` | Hauptknopf, Auswahl, „du bekommst“ als Fläche |
| Quitte als Text | `balanceColors.incomingText` | Beträge, die du bekommst (im hellen Design dunkler, wegen Kontrast) |
| Pflaume | `balanceColors.outgoing`, `outgoingText` | Beträge, die du schuldest, sonst nichts. Material nimmt sie (`secondary`) für manche Bausteine als Voreinstellung, dann die Farben selbst setzen |
| Blatt | `balanceColors.leaf` | Blätter der Früchte, sparsam |
| Frucht | `balanceColors.stem`, `furrow`, `incomingPale`, `outgoingStrong` | Stiel, Furche der Pflaume; blasse Quitte und kräftige Pflaume für die Waage auf Gelb („Quitt!“) |
| Initialen | `AvatarPalette`, `AvatarInk` in `Color.kt` | Acht ruhige Hintergründe für Personen ohne Foto, stabil aus dem Namen gewählt; Schrift darauf mit mindestens 4,5 : 1 Kontrast |
| Hintergrund / Flächen | `background`, `surfaceContainer`, `surfaceContainerHigh` | Grünschwarz bzw. Grünweiß, zwei Stufen darüber |
| Untere Leiste | `surfaceContainer`, `surfaceContainerHigh`, `onSurface`, `onSurfaceVariant` | Fläche, Markierung hinter dem Symbol, aktiver Reiter, übrige Reiter |

Text hat in beiden Designs mindestens 4,5 : 1 Kontrast, `ContrastTest` rechnet das nach. Quittengelb (`primary`) ist deshalb nie Schriftfarbe auf hellem Grund: Dialogknöpfe, Links und Auswahlzeichen nehmen `incomingText`, Textfelder bleiben in den ruhigen Grautönen (`quittFieldColors()`). Der gewählte Reiter unten steht in `onSurface`; Violett heißt nur „du schuldest“. Pausierte und beendete Daueraufträge sind in `onSurfaceVariant` gesetzt, nicht durchscheinend.

Gelb und Violett sind auch bei Rot-Grün-Schwäche gut zu unterscheiden. Zusätzlich steht immer ein Wort oder Vorzeichen dabei („bekommst du“, „schuldest du“, `+`, `−`).

## Schrift

- **Fraunces** (`display*`, `headline*`): Beträge, Titel, Ziffern der Tastatur, Initialen.
- **Source Sans 3** (`title*`, `body*`, `label*`): alles andere, mit gleich breiten Ziffern.

## Maße

Seitenrand 20 dp, Listenzeilen 24 dp. Ecken aus `MaterialTheme.shapes`: 12 (Chip), 18 (Knopf, Taste), 26 (Fläche), 34 (Bottom Sheet). Knöpfe 52 dp hoch, Hauptaktion am unteren Rand 58 dp. Berührungsflächen mindestens 48 dp. Der Knopf unten rechts über Listen (`AddButton`) sieht aus wie jeder Hauptknopf, also Ecken 18 und kein Schatten.

Bei großer Schrift brechen Knöpfe, Umschalter und Chips um, Beträge rücken unter den Namen. Die Kategorien stehen als Raster mit vier Kacheln je Zeile, bei großer Schrift mit zwei. Titel, Datum und „Wiederholen“ darunter haben keine Fläche. Die Namen der Reiter unten wachsen höchstens auf 110 %, sonst passt „Anschaffungen“ nicht in sein Viertel.

Abweichung von der Bildvorlage: Auf der Seite einer Person steht das Bild links, Name und Betrag rechts daneben, damit mehr Buchungen zu sehen sind. Ab 150 % Schriftgröße steht das Bild über dem Namen.

Ausgeliehenes (nicht in der Bildvorlage): Das Bild einer Sache ist eckig mit Ecken 12 (`LoanThumbnail`), damit es sich von den runden Personen abhebt; ohne Foto steht dort eine Kiste. Neben „Anschreiben“ steht unten rechts „Verleihen“ in `surfaceContainerHigh`, also zurückhaltender als der Hauptknopf. Überfälliges steht in der Fehlerfarbe, das Wort „überfällig“ sagt es auch ohne Farbe.

Anschaffungen (nicht in der Bildvorlage): Die Summe und die Beträge stehen in `onSurfaceVariant`, nicht in Quittengelb, denn das Geld schuldet noch niemand. „Aufteilen“ steht als Textknopf rechts in der Zeile, ab 150 % Schriftgröße darunter. Auf der Seite einer Anschaffung stehen unten „Position“ und daneben „Aufteilen“ als Hauptknopf; ohne Betrag ist „Position“ der Hauptknopf. Ab 150 % Schriftgröße stehen die Knöpfe untereinander und der Titel über der Summe statt in der Kopfzeile.

## Die Waage

- Neigung aus `(bekommst − schuldest) / (bekommst + schuldest)`, höchstens 14°. Beide null: waagrecht, leere Schalen.
- Die Schalen hängen immer senkrecht an den Balkenenden, nur der Balken dreht sich.
- Fruchtgröße nach Wurzel des Betrags zwischen 0,7 und 1,35, bezogen auf die größere Seite: Die größere Seite bekommt 1,35, die kleinere `0,7 + 0,65 × √(klein / groß)`. Bei 0 € liegt keine Frucht auf der Schale.
- Maße auf der Zeichenfläche 352 × 212: Drehpunkt 176 / 34 (Radius 11, Loch 4), Arm 112, Balken 7 breit; Fäden ±46 / 92 tief; Schale 108 breit, 21 tief; Standpunkt der Frucht 93 unter dem Balkenende. Umsetzung: `ui/components/BalanceScaleGeometry.kt`.
- Farbumkehr für „Quitt!“: `BalanceScaleDefaults.onIncomingColors()`.
- Bewegung: gedämpfte Feder (`dampingRatio` 0,45, `stiffness` 60). Beim ersten Anzeigen startet sie waagrecht und pendelt sich ein, bei jeder Änderung schwingt sie nach.
- Formen (Zeichenfläche 108 × 108, Standpunkt unten Mitte 54 / 77,5):
  - Quitte: `M54,37C58,34 64,34.5 67,39C69.5,42.75 73.5,46.5 75,52C76.3,56.8 74.5,68 69,73C65.5,76.2 59,77.5 54,77.5C49,77.5 42.5,76.2 39,73C33.5,68 31.7,56.8 33,52C34.5,46.5 38.5,42.75 41,39C44,34.5 50,34 54,37Z`
  - Pflaume: `M54,36C66,36 73,46 73,57C73,69 64,78 54,78C44,78 35,69 35,57C35,46 42,36 54,36Z`, Furche `M54,37C49,46 48.5,62 53,77.5`
  - Blatt: `M55.5,36.5C57,28 65.5,23.5 74.5,25.5C72.5,33.5 64,38.5 55.5,36.5Z`
  - Stiel: `M52.6,38.5C52.4,34 51.4,30.6 49,27.6L52,25.6C54.8,29.2 55.8,33.4 55.8,38.5Z`

## Diagramme

Balken in `colorScheme.primary` mit 1 dp Umriss in `balanceColors.incomingText`, damit sie auch auf hellem Grund erkennbar sind. Nulllinie, keine Gitterlinien. Der gewählte Monat ist voll, die übrigen sind gedämpft; sein Wert steht über dem Balken und der Monatsname ist fett. Ohne Auswahl steht der Wert über dem höchsten Balken. Balken wachsen beim ersten Anzeigen einmal (300 ms).

## Bewegung

Wenige, dafür spürbare Momente: die Waage, der zählende Gesamtbetrag (Ziffern rollen, 450 ms) und der Bildschirm „Quitt!“. Dort füllt sich die Fläche vom Knopf aus mit Quittengelb, die Waage pendelt ins Lot und rastet mit einem kurzen Vibrieren ein. Sonst nur Standard-Übergänge. Sind Animationen im System abgeschaltet, erscheint sofort der Endzustand.

## Ton

Du-Form, kurz, freundlich, nie mahnend. Knöpfe sagen, was passiert: „Anschreiben“, „Quitt machen“, „Buchen“, „Überspringen“. Fehlermeldungen nennen den nächsten Schritt. Leere Seiten laden zum ersten Schritt ein. Wofür eine Buchung war, heißt überall „Titel“ (in der Bildvorlage noch „Notiz“). Sachen statt Geld heißen „Ausgeliehen“; der Knopf dazu „Verleihen“, die Richtungen „Ich leihe Lena“ und „Lena leiht mir“.

| Stelle | Text |
|---|---|
| Übersicht, Saldo positiv / negativ / null | Unterm Strich bekommst du / Unterm Strich schuldest du / Alles im Lot |
| Übersicht leer | Noch nichts angeschrieben. Wer hat zuletzt für wen bezahlt? |
| Daueraufträge leer | Geteiltes Abo, Garage, Vereinsbeitrag: Was regelmäßig anfällt, bucht Quitt von selbst. |
| Anschaffungen leer | Drucker, Grillkohle, Raclette-Abend: Halt fest, was du bezahlt hast. Auf wen du es aufteilst, entscheidest du später. |
| Ausgeglichen | Lena und du seid wieder im Lot. |
| Ausgeliehen, Zeile | verliehen seit 3 Wochen, bis 30. Dez. / bei Lena Maurer seit gestern / 2 Tage überfällig |
| Verleihen ohne Titel und Foto | Ein Titel oder ein Foto genügt. |

## Icons

Material Icons Rounded (`Icons.Rounded.*`). Zuordnung der Kategorien steht einmal in `ui/components/CategoryIcon.kt`.
