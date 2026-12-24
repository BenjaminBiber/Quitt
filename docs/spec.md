# Quitt – was die App können soll

Quitt merkt sich, wer wem wie viel schuldet, und was gerade verliehen ist. Alles bleibt auf dem Handy: Die App hat keine Internet-Berechtigung.

## Begriffe

| Begriff | Bedeutung |
|---|---|
| Person | Jemand, mit dem du Geld verrechnest. Kommt aus den Kontakten oder wird nur mit Namen angelegt. |
| Buchung | Ein Betrag mit Titel, Kategorie und Datum, der zu genau einer Person gehört. |
| Saldo | Summe aller Buchungen einer Person. Positiv (Quitte, gelb): du bekommst Geld. Negativ (Pflaume, violett): du schuldest Geld. |
| Anschreiben | Eine neue Ausgabe erfassen. |
| Anschaffung | Etwas, das ich bezahlt habe, ohne schon zu wissen, wer mitzahlt. Gehört zu keiner Person und zählt in keinem Saldo mit, bis ich sie aufteile. |
| Position | Einzelne Ausgabe innerhalb einer Anschaffung, etwa „Käse“ beim Raclette-Abend, mit Betrag, Titel und Datum. |
| Quitt machen | Eine Rückzahlung buchen, ganz oder in Teilen. |
| Dauerauftrag | Eine Buchung, die sich nach einem festen Rhythmus wiederholt, etwa der Anteil am Netflix-Abo. |
| Ausgeliehen | Eine Sache statt Geld: verliehen (sie ist bei der Person) oder geliehen (sie ist bei mir). Mit Foto, Titel oder beidem, dazu Grund und Frist. Zählt in keinem Saldo mit. |
| Verleihen | Eine Sache als ausgeliehen erfassen. |

Ein Dauerauftrag bucht **in der App**. Quitt überweist nie Geld und spricht mit keiner Bank.

## Anforderungen

### Personen und Kontakte
- **FR-01** Personen lassen sich aus den Handy-Kontakten wählen, mit Suche und Foto, auch mehrere auf einmal. Wer ausgewählt ist, leert die Suche für den Nächsten.
- **FR-02** Nach der Berechtigung `READ_CONTACTS` fragt die App erst, wenn jemand Kontakte auswählen will, und sagt in einem Satz, wofür.
- **FR-03** Ohne Berechtigung bleibt alles nutzbar: einzelner Kontakt über die Auswahl des Systems oder Person nur mit Namen.
- **FR-04** Name, Foto und Nummer werden beim Verknüpfen kopiert, das Foto in den privaten Speicher der App. Verschwindet der Kontakt, bleiben Person, Foto und Buchungen erhalten. Beim App-Start werden Name und Foto verknüpfter Personen aufgefrischt, wenn die Berechtigung besteht; ein selbst vergebener Name bleibt stehen.
- **FR-05** Personen lassen sich umbenennen, archivieren und löschen. Archivierte stehen eingeklappt am Ende der Übersicht, zählen in deren Summen nicht mit und lassen sich auf ihrer Seite wiederherstellen. Löschen nennt die Zahl der Buchungen, die mit verschwinden.

### Buchungen
- **FR-10** Anschreiben: Betrag, eine oder mehrere Personen, wer bezahlt hat, Kategorie, Titel, Datum. Nur Betrag und Person sind Pflicht; ohne Titel gilt der Name der Kategorie.
- **FR-11** Teilen: Ein Gesamtbetrag wird gleichmäßig, nach Anteilen oder mit festen Beträgen verteilt, mit mir oder ohne mich. Die Summe der Teile ergibt immer exakt den Gesamtbetrag.
- **FR-12** Hat die andere Person bezahlt, ist genau eine Person ausgewählt; gebucht wird mein Anteil.
- **FR-13** Buchungen lassen sich ändern und löschen. Löschen lässt sich über eine Snackbar rückgängig machen.
- **FR-14** Quitt machen: voller Saldo oder Teilbetrag. Ist der Saldo danach null, erscheint der Bildschirm „Quitt!“.
- **FR-15** Ab zwei Personen gilt der Betrag wahlweise als Gesamtbetrag (FR-11) oder pro Person. Pro Person bekommt jede gewählte Person genau diesen Betrag gebucht, unabhängig voneinander und ohne mich.
- **FR-16** Beim Quitt machen kann eine Person für andere mitzahlen, deren Saldo in dieselbe Richtung offen ist: für jede den ganzen Saldo oder einen Teil. Jede bekommt ihre eigene Rückzahlung, alle zusammen oder keine; bei den anderen nennt der Titel, über wen das Geld kam.

### Übersicht und Auswertung
- **FR-20** Die Übersicht zeigt Gesamtsaldo, beide Teilsummen, die Waage und alle Personen mit offenem Saldo, sortierbar nach Betrag, Name oder letzter Buchung. Personen ohne offenen Saldo stehen eingeklappt darunter.
- **FR-21** Die Auswertung zeigt für einen Zeitraum die ausgelegten Beträge je Monat und je Kategorie sowie die größten offenen Posten.

### Daueraufträge
- **FR-30** Rhythmus: alle n Wochen, Monate oder Jahre ab einem Startdatum, ohne Ende, bis zu einem Datum oder für eine feste Anzahl. Der 31. wird in kurzen Monaten zum letzten Tag und springt danach zurück auf den 31.
- **FR-31** Je Dauerauftrag wählbar: „automatisch buchen“ oder „vorher fragen“. Beim Fragen kommt eine Benachrichtigung mit den Knöpfen **Buchen** und **Überspringen**.
- **FR-32** Fällige Termine werden täglich im Hintergrund und bei jedem App-Start nachgeholt. Jeder Termin wird höchstens einmal gebucht, auch wenn beides gleichzeitig läuft.
- **FR-33** Pausieren, Ändern, Löschen. Termine während der Pause verfallen. Änderungen gelten nur für künftige Termine, schon gebuchte bleiben.
- **FR-34** Beim Anschreiben macht „Wiederholen“ aus der Buchung einen Dauerauftrag.

### Ausgeliehen
- **FR-60** Verleihen: Person, Richtung (ich verleihe oder ich leihe mir), Foto, Titel, Grund, seit wann und wie lange. Pflicht sind die Person und ein Foto oder ein Titel; ohne Titel heißt es „Ohne Titel“.
- **FR-61** Das Foto kommt aus der Kamera-App oder der Galerie, ohne eigene Kamera- oder Speicher-Berechtigung. Die App legt eine verkleinerte Kopie (höchstens 1024 Pixel Kantenlänge) in ihrem privaten Speicher ab; Kopien, die zu keiner Leihe mehr gehören, verschwinden nach einem Tag beim nächsten Start.
- **FR-62** Frist: ohne, 1 Woche, 2 Wochen, 1 Monat, 3 Monate ab dem Tag des Verleihens oder bis zu einem gewählten Tag. Überfälliges steht in der Fehlerfarbe und mit „überfällig“ im Text.
- **FR-63** Die Seite einer Person zeigt, was ausgeliehen ist, nach Frist sortiert; ein Haken meldet eine Sache als heute zurück, mit „Rückgängig“ in der Snackbar. Zurückgekommenes steht eingeklappt darunter. Die Übersicht zeigt alles Ausgeliehene aller Personen.
- **FR-64** Ausgeliehenes lässt sich ändern, als zurück oder wieder offen melden und nach Rückfrage löschen. Mit einer Person verschwindet auch ihr Ausgeliehenes.

### Anschaffungen
- **FR-70** Ein eigener Reiter hält Anschaffungen fest: Betrag, Titel, Kategorie, Datum, ohne Person. Betrag oder Titel genügt; ohne Titel gilt der Name der Kategorie, ohne Betrag geht es gleich mit den Positionen weiter (FR-75). Oben steht die Summe dessen, was noch nicht aufgeteilt ist.
- **FR-71** „Aufteilen“ öffnet das Anschreiben mit den Angaben der Anschaffung. Bezahlt habe ich, der Betrag steht fest; es gelten die Regeln aus FR-11. Es entstehen normale Buchungen. Eine Anschaffung lässt sich nicht zweimal aufteilen.
- **FR-72** Aufgeteilte Anschaffungen stehen eingeklappt darunter, mit den Namen der Personen. Verschwindet die letzte Buchung daraus, ist die Anschaffung wieder offen.
- **FR-73** Anschaffungen lassen sich ändern und nach Rückfrage löschen. Schon entstandene Buchungen bleiben dabei unverändert.
- **FR-74** Offene Anschaffungen fehlen in Übersicht, Auswertung, Widget und CSV; dort zählen erst die Buchungen.
- **FR-75** Eine Anschaffung sammelt beliebig viele Positionen, auch über längere Zeit. Ihr Betrag ist die Summe der Positionen und des Betrags, der direkt an ihr steht. Aufgeteilt wird immer die ganze Summe, ohne Betrag geht das nicht. Antippen in der Liste öffnet ihre Seite mit allen Positionen und nach dem Aufteilen mit dem Anteil jeder Person.
- **FR-76** Positionen lassen sich hinzufügen, ändern und löschen, solange die Anschaffung offen ist. Ist sie aufgeteilt, stehen sie fest, bis die Buchungen gelöscht sind.

### Erinnern
- **FR-40** Für Personen, die mir etwas schulden, erzeugt die App einen freundlichen Text mit Betrag und den letzten Posten und öffnet das Teilen-Menü (WhatsApp, SMS …). Die App verschickt nichts selbst.
- **FR-41** Sind IBAN und Name hinterlegt, zeigt die App einen GiroCode (EPC-QR), den Banking-Apps scannen. Ist ein PayPal.me-Name hinterlegt, steht der Link mit Betrag im Text. Niemand muss die IBAN abtippen: Ein Knopf im Feld holt sie aus kopiertem Text, den Namen kann der Ausfülldienst des Handys eintragen.

### Rundherum
- **FR-50** Helles und dunkles Design oder wie das System.
- **FR-51** Optionale App-Sperre mit Fingerabdruck, Gesicht oder Geräte-PIN. Gesperrt zeigt auch die App-Übersicht des Systems keine Beträge.
- **FR-52** Sicherung als JSON-Datei an einen selbst gewählten Ort, Wiederherstellen daraus, dazu Export als CSV. Die Sicherung enthält auch Anschaffungen und Ausgeliehenes samt Fotos und ist höchstens 50 MB groß.
- **FR-53** Widget für den Startbildschirm mit Gesamtsaldo und den größten offenen Posten.
- **FR-54** Beträge tippt man wahlweise mit dem Zahlenfeld in Quitt (Standard) oder mit der Zifferntastatur von Android. Die Wahl gilt überall: Anschreiben, Anschaffungen, Daueraufträge, Quitt machen.

## Was Quitt bewusst nicht kann
Kein Konto, keine Cloud, keine gemeinsamen Gruppen über mehrere Handys, keine Bankanbindung, keine Fremdwährungen.

## Qualität
- **NFR-01** Keine Internet-Berechtigung im fertigen APK.
- **NFR-02** Beträge sind ganze Cent (`Long`); nie `Double` oder `Float`.
- **NFR-03** Mindestens Android 8 (API 26).
- **NFR-04** Bedienbar mit TalkBack und bei Schriftgröße 200 %. Farbe ist nie der einzige Hinweis auf die Richtung eines Betrags.
- **NFR-05** Oberfläche auf Deutsch, alle Texte in `res/values`.
