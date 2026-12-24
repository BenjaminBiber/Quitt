# Aufbau

Diese Datei ist der Vertrag zwischen den Tickets. Namen, Pakete und Signaturen gelten wörtlich. Muss etwas abweichen, wird diese Datei im selben Commit angepasst und die Abweichung im Ticket kommentiert.

## Module

| Modul | Inhalt | Regel |
|---|---|---|
| `:core` | Geld, Aufteilen, Wiederholen, Zahlungsdaten, Leihfristen | Reines Kotlin, kein Android, `explicitApi()`, jede Regel mit JUnit-Test |
| `:app` | Datenbank, Kontakte, Hintergrundarbeit, Oberfläche | Compose, Hilt, Room, WorkManager, DataStore, Glance |

Basis-Paket: `io.github.benjaminbiber.quitt` (unten abgekürzt mit `…`).

```
core/…core/money        Money, AmountInput, MoneyParser
core/…core/ledger       Category, EntryKind, Settlement
core/…core/split        Split, SplitCalculator
core/…core/recurrence   Recurrence, Frequency, RecurrenceEnd
core/…core/payment      Iban, GiroCode, PayPalLink
core/…core/reminder     ReminderText, ReminderTone
core/…core/insights     InsightsCalculator, InsightsPeriod, InsightsEntry, Insights
core/…core/search        SearchMatch (Suche im Picker)
core/…core/loan         LoanDirection, LoanPeriod, LoanTerm, LoanStatus, Elapsed
core/…core/image        ImageSize, ImageScale (Fotos verkleinern)
app/…data/model         Person, PersonBalance, Entry, NewEntry, StandingOrder, Loan, NewLoan, Purchase, NewPurchase, PurchaseItem, NewPurchaseItem, IDs
app/…data/db            QuittDatabase, Entities, DAOs, Converters
app/…data/repo          Repository-Interfaces und Room-Umsetzung
app/…data/settings      SettingsRepository (DataStore)
app/…data/backup        BackupFile, BackupService, CsvExporter
app/…contacts           DeviceContact, ContactsSource, ContactSync, ContactPhotos
app/…loan               LoanPhotos, FileLoanPhotos, LoanPhotoCleanup, CameraFiles
app/…standing           StandingOrderProcessor, Worker, Benachrichtigungen
app/…ui/theme           Farben, Schrift, Theme
app/…ui/components      Bausteine aus dem Abschnitt „Bausteine“
app/…ui/format          RelativeDate („gestern“), RecurrenceText („Jeden Monat am 15.“), LoanText („seit 3 Wochen“)
app/…ui/navigation      Routes, QuittNavigator, QuittNavHost, QuittApp
app/…feature/<name>     <Name>Screen.kt, <Name>ViewModel.kt, Hilfsdateien
app/…lock               AppLockController, Sperrbildschirm
app/…time               Clock für Hilt
app/…demo               DemoDataLoader; die Umsetzung liegt nur unter app/src/debug
app/…widget             Glance-Widget
```

## Fachlogik (`:core`)

```kotlin
// Vorzeichen immer aus meiner Sicht: positiv = die Person schuldet mir.
enum class EntryKind { EXPENSE, REPAYMENT }
enum class Category { FOOD, GROCERIES, TRAVEL, HOME, LEISURE, SUBSCRIPTION, GIFT, OTHER }

object Settlement {
    /** Buchungsbetrag einer Rückzahlung: gleicht [balance] um [paid] (> 0, <= |balance|) aus. */
    fun entryAmount(balance: Money, paid: Money): Money
}

/** Eingabe über die Zifferntastatur, unveränderlich. Höchstens 6 Stellen vor und 2 nach dem Komma. */
data class AmountInput(val digits: String = "") {
    fun press(key: AmountKey): AmountInput      // AmountKey: Digit(0..9), Comma, Delete, Clear
    val money: Money
    val display: String                         // "12,5" beim Tippen
    companion object {
        fun of(money: Money): AmountInput       // zum Ändern, ohne Vorzeichen
        fun typed(text: String): AmountInput    // für Textfelder, gleiche Regeln wie die Tastatur
    }
}

object MoneyParser { fun parse(text: String): Money? }   // "12,50", "12.50", "1.234,56 €"

sealed interface Split {
    data object Equal : Split
    data class Shares(val shares: List<Int>) : Split     // je Beteiligtem >= 0, Summe > 0
    data class Exact(val amounts: List<Money>) : Split   // Summe == total
}
object SplitCalculator {
    /** Teile in der Reihenfolge der Beteiligten. Summe == total. Restcents gehen von vorn verteilt
     *  an die größten Reste. Ungültige Eingaben: IllegalArgumentException. */
    fun split(total: Money, partyCount: Int, split: Split): List<Money>
}

enum class Frequency { WEEKLY, MONTHLY, YEARLY }
sealed interface RecurrenceEnd {
    data object Never : RecurrenceEnd
    data class On(val date: LocalDate) : RecurrenceEnd    // einschließlich
    data class After(val count: Int) : RecurrenceEnd      // >= 1
}
data class Recurrence(
    val start: LocalDate, val frequency: Frequency, val interval: Int = 1, val end: RecurrenceEnd = Never,
) {
    /** Immer von [start] aus gerechnet (start.plusMonths(n * interval)), nie vom vorigen Termin. */
    fun occurrences(): Sequence<LocalDate>
    fun dueBetween(afterExclusive: LocalDate?, untilInclusive: LocalDate): List<LocalDate>
    fun nextAfter(date: LocalDate): LocalDate?
    /** Umgerechnet auf einen Monat, für „kommt jeden Monat von selbst dazu“. */
    fun monthlyAmount(amount: Money): Money               // Woche: × 52 / 12, Jahr: / 12, kaufmännisch gerundet
}

@JvmInline value class Iban private constructor(val value: String) {     // ohne Leerzeichen, geprüft
    val formatted: String                                // Vierergruppen
    companion object {
        fun parse(text: String): Iban?                   // null bei falscher Länge oder Prüfziffer
        fun find(text: String): Iban?                    // erste gültige IBAN in kopiertem Text
    }
}
object GiroCode {                                        // EPC069-12, Version 002, höchstens 331 Byte
    fun content(holder: String, iban: Iban, amount: Money, purpose: String): String?
}
object PayPalLink {
    fun parseName(text: String): String?                 // Name oder ganze PayPal.me-Adresse
    fun url(name: String, amount: Money): String
}
enum class ReminderTone { CASUAL, SHORT, FORMAL }
data class ReminderText(val name: String, val amount: Money, val titles: List<String> = emptyList(),
    val payPalUrl: String? = null, val iban: Iban? = null, val holder: String = "") {
    val items: String                                    // höchstens drei verschiedene Titel
    fun compose(tone: ReminderTone): String
}
enum class InsightsPeriod { SIX_MONTHS, TWELVE_MONTHS, THIS_YEAR; fun months(current: YearMonth): List<YearMonth> }
data class InsightsEntry(val kind: EntryKind, val amount: Money, val category: Category, val date: LocalDate)
data class Insights(val spent: Money, val repaid: Money, val months: List<MonthTotal>, val categories: List<CategoryTotal>)
object InsightsCalculator {
    /** Ausgelegt = EXPENSE > 0, zurück = REPAYMENT < 0. [selected] filtert alles außer [Insights.months]. */
    fun calculate(entries: List<InsightsEntry>, months: List<YearMonth>, selected: YearMonth? = null): Insights
}

enum class LoanDirection { LENT, BORROWED }              // verliehen: bei der Person; geliehen: bei mir
enum class LoanPeriod { ONE_WEEK, TWO_WEEKS, ONE_MONTH, THREE_MONTHS; fun dueDate(lentOn: LocalDate): LocalDate }
sealed interface LoanTerm {                              // gespeichert wird nur der Rückgabetag
    fun dueDate(lentOn: LocalDate): LocalDate?
    data object Open; data class For(val period: LoanPeriod); data class Until(val date: LocalDate)
    companion object { fun of(lentOn: LocalDate, due: LocalDate?): LoanTerm }   // passende Frist, sonst Until
}
sealed interface LoanStatus {                            // NoTerm, DueIn(days), DueToday, Overdue(days), Returned(on)
    companion object { fun of(due: LocalDate?, returnedOn: LocalDate?, today: LocalDate): LoanStatus }
}
data class Elapsed(val count: Int, val scale: Scale) {   // bis 13 Tage in Tagen, bis 59 in Wochen, dann Monate, Jahre
    companion object { fun between(from: LocalDate, to: LocalDate): Elapsed }
}
object ImageScale {
    fun fit(size: ImageSize, maxEdge: Int): ImageSize    // nur verkleinern, Seitenverhältnis bleibt
    fun sampleSize(size: ImageSize, maxEdge: Int): Int   // größte Zweierpotenz für BitmapFactory.inSampleSize
}
```

## Daten (`:app`)

```kotlin
@JvmInline value class PersonId(val value: Long)          // ebenso EntryId, StandingOrderId, LoanId, PurchaseId, PurchaseItemId

data class Person(val id: PersonId, val name: String, val contactLookupKey: String?, val photoUri: String?,
    val phone: String?, val archived: Boolean, val createdAt: Instant,
    val nameEdited: Boolean)                              // selbst vergebener Name, folgt dem Kontakt nicht
data class PersonBalance(val person: Person, val balance: Money, val entryCount: Int,
    val lastEntryTitle: String?, val lastEntryDate: LocalDate?)

data class SplitInfo(val groupId: String, val total: Money, val partyCount: Int)
data class Entry(val id: EntryId, val personId: PersonId, val kind: EntryKind, val amount: Money, val title: String,
    val category: Category, val date: LocalDate, val split: SplitInfo?, val standingOrderId: StandingOrderId?,
    val occurrenceDate: LocalDate?, val createdAt: Instant,
    val purchaseId: PurchaseId? = null)                  // Anschaffung, aus deren Aufteilung sie stammt
data class NewEntry(/* wie Entry, ohne id und createdAt */)

enum class BookingMode { AUTOMATIC, ASK }
data class StandingOrder(val id: StandingOrderId, val personId: PersonId, val amount: Money, val title: String,
    val category: Category, val recurrence: Recurrence, val mode: BookingMode, val paused: Boolean,
    val processedUntil: LocalDate?, val createdAt: Instant)
data class NewStandingOrder(/* wie StandingOrder, ohne id, paused, processedUntil, createdAt */)

data class Loan(val id: LoanId, val personId: PersonId, val direction: LoanDirection, val title: String,
    val reason: String, val photoUri: String?, val lentOn: LocalDate, val dueOn: LocalDate?,
    val returnedOn: LocalDate?, val createdAt: Instant) {
    val isReturned: Boolean
    fun status(today: LocalDate): LoanStatus
    companion object { val byDue: Comparator<Loan> }       // Frist zuerst, ohne Frist am Ende
}
data class NewLoan(/* wie Loan, ohne id, returnedOn und createdAt */)

data class PurchaseShare(val personName: String, val amount: Money)
data class PurchaseItem(val id: PurchaseItemId, val amount: Money, val title: String, val date: LocalDate,
    val createdAt: Instant)
data class NewPurchaseItem(/* wie PurchaseItem, ohne id und createdAt */)
data class Purchase(val id: PurchaseId, val ownAmount: Money, val title: String, val category: Category,
    val date: LocalDate, val createdAt: Instant, val shares: List<PurchaseShare>,    // shares: aus den Buchungen
    val items: List<PurchaseItem>) {                       // älteste zuerst
    val amount: Money                                      // ownAmount + Summe der items
    val positionCount: Int
    val canDistribute: Boolean                             // offen und mit Betrag
    val isDistributed: Boolean                             // es gibt mindestens eine Buchung dazu
}
data class NewPurchase(/* wie Purchase, ohne id, createdAt, shares und items; amount wird ownAmount */)

interface PersonRepository {
    fun observeAll(includeArchived: Boolean = false): Flow<List<PersonBalance>>
    fun observe(id: PersonId): Flow<PersonBalance?>
    suspend fun create(name: String): PersonId
    suspend fun upsertFromContact(contact: DeviceContact): PersonId   // gleicher Lookup-Key = gleiche Person
    suspend fun refreshFromContact(contact: DeviceContact): Boolean   // Name (außer selbst vergeben) und Foto
    suspend fun update(person: Person)
    suspend fun delete(id: PersonId)
    suspend fun deleteUnusedPhotos()
}
interface EntryRepository {
    fun observeForPerson(id: PersonId): Flow<List<Entry>>              // neueste zuerst
    fun observeBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<Entry>>
    suspend fun get(id: EntryId): Entry?
    suspend fun add(entries: List<NewEntry>): List<EntryId>            // eine Transaktion
    suspend fun update(entry: Entry)
    suspend fun delete(id: EntryId): Entry?                            // Rückgabe für „Rückgängig“
    suspend fun restore(entry: Entry)
}
interface StandingOrderRepository {
    fun observeAll(): Flow<List<StandingOrder>>
    fun observeForPerson(id: PersonId): Flow<List<StandingOrder>>
    suspend fun get(id: StandingOrderId): StandingOrder?
    suspend fun add(order: NewStandingOrder): StandingOrderId
    /** Nur Person, Betrag, Titel, Kategorie, Wiederholung, Modus; paused und processedUntil bleiben. */
    suspend fun update(order: StandingOrder)
    suspend fun delete(id: StandingOrderId)
    suspend fun pause(id: StandingOrderId)
    suspend fun resume(id: StandingOrderId, today: LocalDate)          // processedUntil = gestern
    /** Buchung anlegen und processedUntil setzen, in einer Transaktion. null = Termin war schon erledigt. */
    suspend fun book(id: StandingOrderId, occurrence: LocalDate): EntryId?
    suspend fun skip(id: StandingOrderId, occurrence: LocalDate)
}
interface LoanRepository {
    fun observeOpen(): Flow<List<Loan>>                                // alle Personen, am längsten weg zuerst
    fun observeForPerson(id: PersonId): Flow<List<Loan>>               // auch Zurückgegebenes, neueste zuerst
    suspend fun get(id: LoanId): Loan?
    suspend fun add(loan: NewLoan): LoanId
    suspend fun update(loan: Loan)                                     // alles außer id und createdAt
    suspend fun markReturned(id: LoanId, on: LocalDate?)               // null = wieder offen
    suspend fun delete(id: LoanId)
    suspend fun deleteUnusedPhotos()                                   // Kopien vom letzten Tag bleiben
}
interface PurchaseRepository {                                         // aufgeteilt wird über EntryRepository.add
    fun observeAll(): Flow<List<Purchase>>                             // neueste zuerst
    suspend fun get(id: PurchaseId): Purchase?
    suspend fun add(purchase: NewPurchase): PurchaseId
    suspend fun update(purchase: Purchase)                             // ändert keine Buchungen
    suspend fun delete(id: PurchaseId)                                 // Buchungen bleiben, Positionen gehen mit
    // false: aufgeteilt oder nicht mehr da, dann ändert sich nichts
    suspend fun addItem(id: PurchaseId, item: NewPurchaseItem): Boolean
    suspend fun updateItem(id: PurchaseItemId, item: NewPurchaseItem): Boolean
    suspend fun deleteItem(id: PurchaseItemId): Boolean
}
```

### Tabellen (Room, Version 5, Schema exportiert nach `app/schemas`)

| Tabelle | Spalten | Schlüssel |
|---|---|---|
| `persons` | id, name, contactLookupKey?, photoUri?, phone?, archived, createdAt (ms), nameEdited (seit 2) | UNIQUE(contactLookupKey) |
| `entries` | id, personId, kind, amountCents, title, category, dateEpochDay, splitGroupId?, splitTotalCents?, splitPartyCount?, standingOrderId?, occurrenceEpochDay?, createdAt, purchaseId? (seit 4) | FK person CASCADE, FK standingOrder SET NULL, FK purchase SET NULL, INDEX(purchaseId), INDEX(personId, dateEpochDay), UNIQUE(standingOrderId, occurrenceEpochDay) |
| `standing_orders` | id, personId, amountCents, title, category, frequency, interval, startEpochDay, endKind, endEpochDay?, endCount?, mode, paused, processedUntilEpochDay?, createdAt | FK person CASCADE |
| `loans` (seit 3) | id, personId, direction, title, reason, photoUri?, lentEpochDay, dueEpochDay?, returnedEpochDay?, createdAt | FK person CASCADE, INDEX(personId), INDEX(returnedEpochDay) |
| `purchases` (seit 4) | id, amountCents (ohne Positionen), title, category, dateEpochDay, createdAt | |
| `purchase_items` (seit 5) | id, purchaseId, amountCents, title, dateEpochDay, createdAt | FK purchase CASCADE, INDEX(purchaseId) |

Enums stehen als Name in der Datenbank. Der Saldo wird immer aus den Buchungen berechnet und nirgends gespeichert. Ebenso berechnet ist, ob eine Anschaffung aufgeteilt ist: Das ist sie, solange eine Buchung auf sie verweist. Deshalb ist sie nach dem Löschen der letzten Buchung von selbst wieder offen.

„Aufteilen“ öffnet `EntryEditor(purchaseId)`. Der Editor übernimmt Betrag (samt Positionen), Titel, Kategorie und Datum, lässt den Betrag fest und schreibt `purchaseId` in jede Buchung. Vor dem Speichern prüft er noch einmal, ob die Anschaffung offen ist.

`photoUri` zeigt auf eine Kopie unter `files/contact-photos`, benannt nach dem Hash des Bildes (`ContactPhotos`, `FileContactPhotos`). Angelegt wird sie beim Verknüpfen und beim Auffrischen, gelöscht mit der Person oder beim nächsten Start. Die Sicherung enthält nur die Adresse, nicht das Bild; auf einem neuen Handy holt das Auffrischen das Foto aus dem Kontakt.

Fotos von Ausgeliehenem liegen unter `files/loan-photos`, ebenfalls nach dem Hash benannt, als JPEG mit höchstens 1024 Pixeln Kantenlänge und nach EXIF gedreht (`LoanPhotos`, `FileLoanPhotos`). Die Drehung liest `androidx.exifinterface`, das als Abhängigkeit anderer Bibliotheken ohnehin in der App steckt. Die Kamera-App schreibt über den `FileProvider` nach `cache/camera` (`CameraFiles`), die Galerie liefert eine `content://`-Adresse; beides wird sofort kopiert, eine eigene Berechtigung braucht es nicht. `LoanPhotoCleanup` löscht beim Start Kopien, die keiner Leihe gehören und älter als ein Tag sind: Jüngere gehören vielleicht zu einem Entwurf, der den Neustart der App im `SavedStateHandle` überlebt hat. Anders als Kontaktfotos gibt es diese Bilder nirgends sonst, deshalb enthält die Sicherung sie.

### Fällige Termine

`processedUntil` ist die Wassermarke: Alles bis zu diesem Tag ist gebucht oder übersprungen. Fällig ist `recurrence.dueBetween(processedUntil, heute)`. Wird eine automatische Buchung von Hand gelöscht, kommt sie deshalb nicht wieder. Im Modus `ASK` lässt sich immer nur der älteste offene Termin beantworten.

```kotlin
// app/…standing
data class PendingOccurrence(val order: StandingOrder, val person: Person, val date: LocalDate, val moreWaiting: Int)
@Singleton class StandingOrderProcessor {
    /** Bucht alle fälligen AUTOMATIC-Termine und liefert die offenen ASK-Termine (je Auftrag den ältesten). */
    suspend fun run(before: suspend () -> Unit = {}): List<PendingOccurrence>   // before: unter derselben Sperre, fürs Wiederherstellen
    fun observePending(): Flow<List<PendingOccurrence>>   // rechnet auch um Mitternacht neu
}
class StandingOrderActionHandler {
    /** Bucht oder überspringt genau diesen Termin, nimmt die Benachrichtigung weg und fragt ggf. nach dem nächsten. */
    suspend fun answer(id: StandingOrderId, occurrence: LocalDate, book: Boolean)
}
class StandingOrderNotifier { fun show(pending: List<PendingOccurrence>); fun cancel(id: StandingOrderId) }
class StandingOrderScheduler { fun schedule(workManager: WorkManager); fun onAppStart(workManager: WorkManager, scope: CoroutineScope): Job }
// StandingOrderWorker (täglich gegen 8 Uhr), StandingOrderActionReceiver (nicht exportiert)
```

Antworten aus der App heraus (Ticket „Daueraufträge anlegen und verwalten“) laufen ebenfalls über `StandingOrderActionHandler.answer`, damit eine offene Benachrichtigung verschwindet.

„Wiederholen“ beim Anschreiben nutzt `RecurrencePicker` und `RecurrenceInput` aus `feature/standing`. Beim Speichern legt `EntryEditorViewModel` je Person einen automatischen Dauerauftrag an (Start = Datum der Buchung) und ruft `StandingOrderProcessor.run()`; eine normale Buchung entsteht dabei nicht, die erste bucht der Processor.

### Sicherung

```kotlin
// app/…data/backup
class BackupService {
    suspend fun export(target: Uri); suspend fun exportCsv(target: Uri)   // werfen, wenn das Schreiben scheitert
    suspend fun read(source: Uri): BackupReading                          // Valid(file) oder Rejected(problem), ändert nichts
    suspend fun restore(file: BackupFile)                                 // eine Transaktion, danach StandingOrderProcessor
}
```

Format: `{"format":"quitt-backup","version":3,"createdAt":…,"persons":[…],"entries":[…],"standingOrders":[…],"loans":[…],"purchases":[…]}`, Beträge in Cent, Daten nach ISO, IDs wie in der Datenbank. `loans` kam mit Version 2, das Foto steht als Base64 im Feld `photo`; eine Datei der Version 1 hat keine `loans` und bleibt lesbar. `purchases` und `purchaseId` an den Buchungen kamen mit Version 3; jede Anschaffung führt ihre Positionen in `items`. Höchstens `BackupDocuments.MAX_BYTES` (50 MB): Größer schreibt `export` nicht, weil `read` sie ablehnen würde. Beim Wiederherstellen landen die Fotos vor der Transaktion im Speicher. Einstellungen und Zahlungsdaten fehlen bewusst. `BackupCodec` überliest unbekannte Felder und lehnt höhere Versionen ab, `BackupValidator` prüft Verweise, doppelte IDs und Wertebereiche. Bekommt eine Tabelle eine neue Spalte, gehört sie auch in `BackupFile`, mit Standardwert für ältere Dateien.

### Einstellungen (DataStore)

```kotlin
data class Settings(val theme: ThemeMode, val appLock: Boolean, val overviewSort: OverviewSort,
    val payment: PaymentDetails, val numberPad: NumberPad) // SYSTEM, false, AMOUNT, leer, QUITT
data class PaymentDetails(val holder: String, val iban: String, val payPalName: String)
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class NumberPad { QUITT, ANDROID }                    // als LocalNumberPad in der Oberfläche
enum class OverviewSort { AMOUNT, NAME, RECENT }              // FR-20: Betrag, Name, letzte Buchung
interface SettingsRepository { val settings: Flow<Settings>; suspend fun update(transform: (Settings) -> Settings) }
```

Enums stehen als Name in DataStore; fehlende, leere oder unbekannte Werte ergeben den Standard.

### App-Sperre

```kotlin
// app/…lock
enum class LockState { Locked, Unlocked }
@Singleton class AppLockController {                          // ein Kaltstart ist immer gesperrt
    val state: StateFlow<LockState>                           // zählt nur bei Settings.appLock
    val deviceLockMissing: StateFlow<Boolean>                 // einmal melden, dann noticeSeen()
    fun onBackground(); fun onForeground()                    // über 60 s im Hintergrund: gesperrt
    fun unlock()                                              // nur nach erfolgreicher Anmeldung
    fun noticeSeen()
    suspend fun enable(); suspend fun disable()
    suspend fun releaseIfDeviceLockMissing()                  // Gerät ohne Sperre: App-Sperre abschalten
}
interface BiometricAuthenticator {
    fun availability(): AuthAvailability                      // Available, NoDeviceLock, TemporarilyUnavailable
    suspend fun authenticate(activity: FragmentActivity, title: String): AuthResult
}
```

`MainActivity` legt `AppLockGate` um `QuittApp`: Gesperrt wird der Inhalt nicht komponiert, Deep Links warten bis nach dem Entsperren. `FLAG_SECURE` folgt `Settings.appLock`. Die Dauer im Hintergrund misst `ElapsedTime` (`SystemClock.elapsedRealtime`), weil sich die `Clock` verstellen lässt.

Zeit kommt immer aus einer injizierten `java.time.Clock`, nie aus `LocalDate.now()` ohne Uhr.

### Beispieldaten

In der Debug-App füllt fünfmaliges Tippen auf die Version (Einstellungen → Über Quitt) eine leere App mit den erfundenen Daten der Bildvorlage, dazu Ausgeliehenem ohne Fotos und drei offenen Anschaffungen. `SettingsScreen` bekommt dafür ein `Optional<DemoDataLoader>`. Die Umsetzung `DemoData` liegt in `app/src/debug`; im Release bleibt das Optional leer und das Tippen ohne Wirkung.

Tests holen sich die Datenbank über `inMemoryDatabase()` aus `app/src/test/…/data/TestDatabase.kt` und die erfundenen Daten der Bildvorlage über `Fixtures` (heute = 16.12.2026).

### Widget

```kotlin
// app/…widget
sealed interface WidgetState { data object Locked; data class Content(val total: Money, val people: List<WidgetPerson>) }
class WidgetStateSource { val states: Flow<WidgetState> }      // bei aktiver App-Sperre Locked, ohne Namen und Beträge
@Singleton class WidgetUpdater {
    fun start(scope: CoroutineScope): Job                      // beobachtet, solange der Prozess läuft, gebündelt (500 ms)
    suspend fun update()                                       // sofort; nach Arbeit im Hintergrund aufrufen
}
```

Das Widget zeigt höchstens fünf Personen; bei wenig Höhe oder großer Schrift so viele, wie ganz hineinpassen. Sie stehen mit festem Abstand von oben. Ab der Stufe `QuittWidget.ROOMY`, also auf den meisten Handys bei 4×2, ist die Schrift größer. Wer im Hintergrund bucht, ruft danach `WidgetUpdater.update()` auf.

## Navigation

```kotlin
@Serializable sealed interface Route
// Reiter:  Overview, Purchases, StandingOrders, Insights
// Seiten:  PersonDetail(personId), EntryEditor(personId? = null, entryId? = null, purchaseId? = null),
//          StandingOrderEditor(orderId? = null, personId? = null), PersonPicker(multiple = true),
//          LoanEditor(personId? = null, loanId? = null), PurchaseEditor(purchaseId? = null),
//          PurchaseDetail(purchaseId), PurchaseItemEditor(purchaseId, itemId? = null),
//          Settle(personId), Remind(personId), PaymentDetailsEditor, SettingsPage, BackupPage

interface QuittNavigator {
    fun open(route: Route)
    fun back()
    fun finishPicking(ids: List<PersonId>)                 // schließt PersonPicker mit Ergebnis
    /** Ergebnis des Pickers, wird beim Lesen verbraucht. */
    val pickedPersons: StateFlow<List<PersonId>?>
    fun consumePickedPersons()
}
```

Jede Seite ist `@Composable fun <Name>Screen(navigator: QuittNavigator, …Argumente)` in `feature/<name>/<Name>Screen.kt` und lädt ihr ViewModel selbst. `QuittNavHost` ruft genau diese Funktionen auf. Feature-Tickets ersetzen nur den Inhalt ihres Platzhalters und fassen `QuittNavHost` nicht an.

| Route | Paket | Ticket-Thema |
|---|---|---|
| Overview | `feature/overview` | Übersicht |
| PersonDetail | `feature/person` | Person |
| PersonPicker | `feature/picker` | Kontakte |
| EntryEditor | `feature/entry` | Anschreiben |
| Settle | `feature/settle` | Quitt machen |
| StandingOrders, StandingOrderEditor | `feature/standing` | Daueraufträge |
| LoanEditor | `feature/loan` | Ausgeliehen |
| Purchases, PurchaseDetail, PurchaseEditor, PurchaseItemEditor | `feature/purchase` | Anschaffungen |
| Remind, PaymentDetailsEditor | `feature/remind` | Erinnern |
| Insights | `feature/insights` | Auswertung |
| SettingsPage | `feature/settings` | Einstellungen |
| BackupPage | `feature/backup` | Sicherung |

## Bausteine (`ui/components`)

```kotlin
@Composable fun BalanceScale(incoming: Money, outgoing: Money, modifier: Modifier = Modifier, colors: BalanceScaleColors = BalanceScaleDefaults.colors())   // onIncomingColors() für „Quitt!“
@Composable fun RollingAmount(amount: Money, modifier: Modifier = Modifier, style: TextStyle = …, color: Color = …)
@Composable fun AmountText(amount: Money, modifier: Modifier = Modifier, style: TextStyle = …, signed: Boolean = false, neutral: Boolean = false)
@Composable fun PersonAvatar(name: String, photoUri: String?, modifier: Modifier = Modifier, size: Dp = 46.dp)
@Composable fun PersonBalanceRow(person: PersonBalance, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier)
@Composable fun AmountKeypad(onKey: (AmountKey) -> Unit, modifier: Modifier = Modifier)
@Composable fun QuittButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, style: QuittButtonStyle = Primary, enabled: Boolean = true)
@Composable fun QuittChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null)
@Composable fun SegmentedChoice(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)
@Composable fun AddButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, expanded: Boolean = true, icon: ImageVector = Icons.Rounded.Add, secondary: Boolean = false)   // Hauptknopf unten rechts über Listen
@Composable fun AddButtons(secondary: @Composable () -> Unit, primary: @Composable () -> Unit, modifier: Modifier = Modifier, onHeight: (Dp) -> Unit = {})   // „Verleihen“ neben „Anschreiben“, bricht bei großer Schrift um; die Liste lässt am Ende so viel Platz, wie die Knöpfe hoch sind
@Composable fun DialogButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)
@Composable fun DateDialog(date: LocalDate, onDate: (LocalDate) -> Unit, onDismiss: () -> Unit, latest: LocalDate? = null, earliest: LocalDate? = null)
@Composable fun quittFieldColors(): TextFieldColors      // für jedes Textfeld
@Composable fun DateTile(date: LocalDate, modifier: Modifier = Modifier, highlighted: Boolean = false)
@Composable fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null)
@Composable fun EmptyState(text: String, actionLabel: String, onAction: () -> Unit, modifier: Modifier = Modifier)
@Composable fun GroupToggle(text: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier)   // „Quitt (3)“, „Zurück (2)“
@Composable fun LoanThumbnail(photoUri: String?, modifier: Modifier = Modifier, size: Dp = 46.dp)   // eckig, ohne Foto eine Kiste
@Composable fun LoanRow(loan: Loan, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier, personName: String? = null, trailing: (@Composable () -> Unit)? = null)
@Composable fun PageScaffold(title: String?, onBack: (() -> Unit)?, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}, bottomBar: @Composable () -> Unit = {}, content: @Composable (PaddingValues) -> Unit)
val Category.icon: ImageVector
@get:StringRes val Category.label: Int
```

Hinweise zur Verwendung:

- `AmountText` ohne `signed` zeigt den Betrag ohne Vorzeichen, die Richtung nennt ein Wort daneben („bekommst du“). `RollingAmount` zeigt immer den Betrag ohne Vorzeichen.
- `QuittButton` ist mindestens 52 dp hoch; die Hauptaktion am unteren Rand ruft ihn mit `Modifier.height(58.dp)` auf. `QuittButtonStyle`: `Primary`, `Secondary`, `OnIncoming` (dunkel auf Quittengelb, für „Quitt!“).
- `BalanceScaleDrawing` zeichnet die Waage mit vorgegebener Neigung; „Quitt!“ bewegt sie damit selbst von der alten Neigung ins Lot (`BalanceScaleSpring`).
- `PersonBalanceRow` stellt ab Schriftgröße 150 % den Betrag unter den Namen.

```kotlin
// ui/format
object RelativeDate {
    fun format(date: LocalDate, today: LocalDate, todayText: String, yesterdayText: String, locale: Locale = Locale.GERMANY): String
    fun isNamedDay(date: LocalDate, today: LocalDate): Boolean        // heute oder gestern: ohne „am“
}
@Composable fun relativeDate(date: LocalDate, today: LocalDate): String              // „gestern“, „Samstag“, „28. November“
@Composable fun relativeDateInSentence(date: LocalDate, today: LocalDate): String    // „gestern“, „am Samstag“
object LoanText {
    fun title(loan: Loan, resources: Resources): String                // leer: „Ohne Titel“
    fun line(loan: Loan, today: LocalDate, resources: Resources, personName: String? = null): String
}                                                                      // „verliehen seit 3 Wochen, bis 30. Dez.“, „bei Lena seit gestern“
```

## Damit parallele Tickets sich nicht stören

- Bibliotheken stehen schon im Versionskatalog und in `app/build.gradle.kts`. Eine neue nur mit Begründung im Ticket.
- Texte liegen je Bereich in einer eigenen Datei: `res/values/strings_<bereich>.xml`, Schlüssel mit Präfix `<bereich>_`.
- Ausnahme: Die Sätze der Erinnerung stehen in `:core` (`ReminderText`), weil sie eine Nachricht an andere sind und dort ohne Android getestet werden.
- Hilt-Module liegen im Paket ihres Bereichs, kein gemeinsames Sammelmodul. `DatabaseModule` steht für sich, damit Tests nur die Datenbank austauschen können.
- Das Datenbankschema Version 1 ist mit 0.1.0 ausgeliefert, Version 2 kommt mit 0.1.2, Version 3 (Ausgeliehenes) mit 0.2.0, Version 4 (Anschaffungen) und 5 (ihre Positionen) mit der nächsten Version. Jede Änderung braucht eine neue Version samt Migration und Migrationstest (`QuittDatabaseMigrationTest`).

## Tests

- `:core`: JUnit 4 und Truth.
- Room, Repositories, ViewModels, Worker: Robolectric mit In-Memory-Datenbank, Coroutines-Test, Turbine.
- Oberfläche: Compose-Test unter Robolectric, dazu je Bildschirm mindestens ein Roborazzi-Bild (dunkel und hell) unter `app/src/test/screenshots/<bereich>_<zustand>.png`. Das Bild selbst ansehen und mit der Bildvorlage vergleichen.
- `FullJourneyTest` führt mit echter Datenbank und verstellbarer Uhr durch die ganze App, von der ersten Person bis „Quitt!“.
- `AccessibilityTest` prüft alle Seiten bei 100 % und 200 % Schrift auf stumme Bedienelemente und Berührungsflächen, die sich überdecken; `ContrastTest` rechnet die Farbpaare aus `Color.kt` nach.
- Auf Datenbank und ViewModel warten Tests mit `await` aus `app/src/test/…/Await.kt`. ViewModels, die ihren Zustand in `mutableStateOf` halten, laufen dabei auf der Hauptschleife, nicht auf `UnconfinedTestDispatcher`: Dort überschreiben sich gleichzeitige Antworten der Datenbank.
- Tests mit Datenbank geben jedes ViewModel an `ViewModels.keep` (`app/src/test/…/ViewModels.kt`) und rufen vor `db.close()` `finish()` auf. Sonst arbeitet es auf der geschlossenen Datenbank weiter, und die Ausnahme lässt einen späteren, unbeteiligten Test scheitern.
- Arbeit beim App-Start (`onAppStart`) fängt ihre Ausnahmen selbst ab und schreibt sie ins Log. Ein Fehler dort darf die App nicht beenden.
- `pwsh scripts/make-boards.ps1` setzt die Bilder zu den Tafeln unter `docs/images` zusammen.
- CI vergleicht die Bilder nicht pixelgenau, weil Windows und Linux Schrift verschieden glätten. Sie dienen der Sichtprüfung.
