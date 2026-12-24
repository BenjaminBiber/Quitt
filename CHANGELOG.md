# Änderungen

Format nach [Keep a Changelog](https://keepachangelog.com/de/1.1.0/).

## [Unveröffentlicht]

### Neu
- Du hast etwas besorgt und weißt noch nicht, wer mitzahlt? Im neuen Reiter „Anschaffungen“ hältst du es mit Betrag, Titel, Kategorie und Datum fest. Später tippst du auf „Aufteilen“ und wählst die Personen, gleichmäßig, nach Anteilen oder mit festen Beträgen. Bis dahin zählt es in keinem Saldo mit. Löschst du die Buchungen wieder, ist die Anschaffung erneut offen.
- Kommt für eine Anschaffung mehr zusammen, sammelst du es als Positionen: „Raclette-Abend“ nur mit Titel anlegen, dann über Tage Käse, Getränke und alles Weitere hinzufügen. Aufgeteilt wird die Summe. Danach zeigt die Seite, wer wie viel zahlt, und bei jeder Person steht ihr Anteil als „Raclette-Abend“.
- Die Sicherung enthält auch die Anschaffungen. Ältere Versionen von Quitt können solche Sicherungen nicht einlesen.
- Zahlt jemand für andere mit, buchst du das jetzt in einem Schritt: beim Quitt machen „Auch für andere“ antippen und auswählen, für wen. Für jede Person gilt der ganze offene Betrag oder nur ein Teil. Bei ihr steht dann zum Beispiel „Bar über Lena“.

## [0.2.0]

### Neu
- Neben Geld hält Quitt jetzt auch fest, was du verliehen oder dir geliehen hast: „Verleihen“ auf der Übersicht oder der Seite einer Person, dann ein Foto aus Kamera oder Galerie, ein Titel oder beides, dazu ein Grund und wie lange. Auf der Seite der Person siehst du alles Ausgeliehene, ein Haken meldet es als zurück. Überfälliges ist rot markiert.
- Die Sicherung enthält auch das Ausgeliehene samt Fotos. Ältere Versionen von Quitt können solche Sicherungen nicht einlesen.

## [0.1.3]

### Behoben
- Im Widget stehen die Namen jetzt beieinander, statt über die ganze Höhe verteilt zu schweben. Auf großen Widgets ist die Schrift größer, und es passen bis zu fünf Personen hinein. Drei Spalten breit zeigt es nicht mehr nur zwei.
- Ein Fehler beim Lesen des Adressbuchs kann die App beim Start nicht mehr beenden.

## [0.1.2]

### Neu
- Wählst du mehrere Personen, kannst du den Betrag auch pro Person eingeben: „Pro Person“ antippen, 16,50 € eintippen, und jeder bekommt 16,50 € angeschrieben. Mit „Wiederholen“ geht das auch monatlich.
- In den Einstellungen wählst du, womit du Beträge tippst: mit dem Zahlenfeld in Quitt wie bisher oder mit der Tastatur von Android.

### Geändert
- Suchst du in der Personenauswahl jemanden und tippst ihn an, leert sich die Suche gleich für den Nächsten. Der Knopf zum Übernehmen steht jetzt über der Tastatur statt dahinter.
- Auf der Seite einer Person steht das Bild links, Name und Betrag rechts daneben. So passen mehr Buchungen auf den Bildschirm.

### Behoben
- Archivierte Personen stehen jetzt eingeklappt am Ende der Übersicht, samt offenem Betrag, und lassen sich von dort wieder hervorholen. In den Summen oben zählen sie nicht mit.
- Das Foto einer Person bleibt, auch wenn du den Kontakt im Handy löschst.
- Benennst du eine Person aus deinen Kontakten um, bleibt dein Name nach dem nächsten Start stehen.

## [0.1.1]

### Geändert
- Beim Anschreiben und bei Daueraufträgen siehst du alle acht Kategorien auf einen Blick, statt durch eine abgeschnittene Reihe zu wischen. Titel, Datum und „Wiederholen“ stehen schlicht darunter.

## [0.1.0]

Die erste Version.

### Neu
- Die Übersicht zeigt, was unterm Strich bleibt, wiegt auf einer Marktwaage Bekommen (Quitte) gegen Schulden (Pflaume) ab und listet alle offenen Salden, sortierbar nach Betrag, Name oder letzter Buchung.
- Personen wählst du mit Suche und Foto aus den Kontakten, auch mehrere auf einmal. Ohne Freigabe der Kontakte gehen die Auswahl des Systems oder nur ein Name.
- Ausgaben schreibst du in drei Handgriffen an: Betrag, Person, fertig. Wer will, teilt gleichmäßig, nach Anteilen oder mit festen Beträgen auf den Cent genau und ändert die Buchung später.
- Die Seite einer Person zeigt Saldo, Daueraufträge und alle Buchungen nach Monaten. Buchungen löschst du mit einem Wisch (samt „Rückgängig“), die Person selbst kannst du umbenennen, archivieren oder löschen.
- Mit „Quitt machen“ buchst du eine Rückzahlung ganz oder in Teilen, und wenn alles ausgeglichen ist, pendelt die Waage auf quittengelbem Grund ins Lot.
- Daueraufträge buchen wiederkehrende Beträge von selbst oder fragen vorher; buchen und überspringen geht direkt aus der Benachrichtigung. Verpasste Termine holt Quitt nach, jeder wird nur einmal gebucht, auch am Monatsende.
- „Wiederholen“ beim Anschreiben macht aus einer Ausgabe direkt einen Dauerauftrag.
- Wer dir etwas schuldet, bekommt über „Erinnern“ einen freundlichen Text in drei Tonlagen, auf Wunsch mit PayPal-Link und einem GiroCode, den Banking-Apps scannen.
- Die Auswertung zeigt, wie viel du in welchem Monat und wofür ausgelegt hast, was davon zurückkam und wer die größten offenen Posten hat.
- Ein Widget zeigt auf dem Startbildschirm, was unterm Strich bleibt und wo am meisten offen ist. Über sein Plus oder einen langen Druck auf das App-Symbol schreibst du sofort etwas an.
- In den Einstellungen wählst du helles oder dunkles Design und sperrst Quitt auf Wunsch mit Fingerabdruck, Gesicht oder Geräte-PIN; dann zeigt auch die App-Übersicht des Handys keine Beträge.
- Unter „Sicherung“ speicherst du alle Daten in einer Datei an einem Ort deiner Wahl, stellst sie nach einer Vorschau wieder her und gibst deine Buchungen als CSV für Excel aus.
- Deine IBAN musst du nicht abtippen: In der Banking-App kopieren, in den Zahlungsdaten auf „Einfügen“ tippen, und Quitt findet sie auch mitten im Text. Den Namen trägt auf Wunsch Google oder dein Passwort-Manager ein.
- Quitt lässt sich mit TalkBack und mit Schriftgröße 200 % bedienen, in beiden Designs mit gut lesbarem Kontrast.
- Alles bleibt auf dem Handy: Quitt hat keine Internet-Berechtigung.
