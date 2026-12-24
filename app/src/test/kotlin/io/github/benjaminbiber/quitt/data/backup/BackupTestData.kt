package io.github.benjaminbiber.quitt.data.backup

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.NewPurchaseItem
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.data.repo.RoomLoanRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPurchaseRepository
import io.github.benjaminbiber.quitt.loan.FakeLoanPhotos
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderTestData
import java.io.File
import java.time.Clock
import java.time.LocalDate

/** Sicherungsdienst über einer Test-Datenbank, dazu Dateien im Ordner [folder] und Fotos im Speicher. */
class BackupTestData(val db: QuittDatabase, private val folder: File, clock: Clock = Fixtures.clock) {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    val data = StandingOrderTestData(db, clock)
    val photos = FakeLoanPhotos()
    val loans = RoomLoanRepository(db, clock, photos)
    val purchases = RoomPurchaseRepository(db, clock)
    val service = BackupService(
        db,
        BackupDocuments(context),
        CsvExporter(context),
        data.processor,
        StandingOrderNotifier(context),
        photos,
        clock,
    )

    fun file(name: String): File = File(folder, name)

    fun uri(name: String): Uri = file(name).toUri()

    /** Alle Zeilen aller Tabellen, zum Vergleichen. */
    suspend fun rows(): List<Any> = db.backupDao().run {
        persons() + entries() + standingOrders() + loans() +
            purchases() + purchaseItems()
    }

    /**
     * Personen der Bildvorlage samt archivierter Person, Kontaktdaten, Daueraufträgen jeder Art und Ausgeliehenem:
     * mit Foto, zurückgegeben, geliehen. Dazu eine offene und eine aufgeteilte Anschaffung.
     */
    suspend fun insertEverything(): StandingOrderId {
        val people = Fixtures.insertMockup(data.persons, data.entries)
        val lena = requireNotNull(db.personDao().getById(people.lena.value))
        db.personDao().update(
            lena.copy(contactLookupKey = "key-lena", photoUri = "content://foto/1", nameEdited = true),
        )
        val tom = requireNotNull(db.personDao().getById(people.tom.value))
        db.personDao().update(tom.copy(archived = true))
        val fuel = data.addFuel(people.tom, LocalDate.of(2026, 10, 15))
        data.addFuel(people.jonas, day, frequency = Frequency.YEARLY, end = RecurrenceEnd.On(day.plusYears(3)))
        val ask = data.addFuel(people.lena, day, mode = BookingMode.ASK, end = RecurrenceEnd.After(5), cents = -7_77)
        data.orders.skip(ask, day)
        data.orders.pause(data.addFuel(people.lena, day, frequency = Frequency.WEEKLY, title = "Öl & „Süßes“"))
        data.processor.run()
        val photo = requireNotNull(photos.store(PHOTO))
        loans.add(NewLoan(people.lena, LoanDirection.LENT, "Bohrmaschine", "Regal", photo, day, day.plusWeeks(2)))
        val tent = loans.add(NewLoan(people.jonas, LoanDirection.LENT, "Zelt", "", null, day.minusDays(30), null))
        loans.markReturned(tent, day.minusDays(2))
        loans.add(NewLoan(people.tom, LoanDirection.BORROWED, "", "Umzug", photo, day, null))
        purchases.add(NewPurchase(Money(129_00), "Drucker", Category.HOME, day))
        val shared = purchases.add(NewPurchase(Money(40_00), "Grillkohle", Category.GROCERIES, day))
        purchases.addItem(shared, NewPurchaseItem(Money(6_50), "Anzünder", day))
        purchases.addItem(shared, NewPurchaseItem(Money(3_50), "Grillzange", day.plusDays(1)))
        val share = Fixtures.entry(people.lena, 20_00, "Grillkohle", Category.GROCERIES, day)
        data.entries.add(listOf(share.copy(purchaseId = shared)))
        return fuel
    }

    companion object {
        private val day = LocalDate.of(2026, 12, 1)

        /** Kein echtes JPEG; für die Sicherung zählen nur die Bytes. */
        val PHOTO = byteArrayOf(-1, -40, -1, -32, 0, 16, 74, 70, 73, 70)

        fun backup(
            persons: List<BackupPerson> = listOf(person()),
            entries: List<BackupEntry> = listOf(entry()),
            orders: List<BackupStandingOrder> = listOf(order()),
            loans: List<BackupLoan> = listOf(loan()),
            purchases: List<BackupPurchase> = listOf(purchase()),
        ) = BackupFile(
            createdAt = now,
            persons = persons,
            entries = entries,
            standingOrders = orders,
            loans = loans,
            purchases = purchases,
        )

        fun purchase(id: Long = 1, cents: Long = 129_00, date: LocalDate = day) =
            BackupPurchase(id, cents, "Drucker", Category.HOME, date, now)

        fun item(id: Long = 1, cents: Long = 3_50) = BackupPurchaseItem(id, cents, "Papier", day, now)

        fun person(id: Long = 1, lookupKey: String? = null) =
            BackupPerson(id, "Lena Maurer", contactLookupKey = lookupKey, createdAt = now)

        fun entry(
            id: Long = 1,
            personId: Long = 1,
            cents: Long = 12_00,
            orderId: Long? = null,
            occurrence: LocalDate? = null,
            date: LocalDate = day,
        ) = BackupEntry(
            id = id,
            personId = personId,
            kind = EntryKind.EXPENSE,
            amountCents = cents,
            title = "Pizza",
            category = Category.FOOD,
            date = date,
            standingOrderId = orderId,
            occurrenceDate = occurrence,
            createdAt = now,
        )

        fun order(id: Long = 1, personId: Long = 1, interval: Int = 1, endCount: Int? = null, end: LocalDate? = null) =
            BackupStandingOrder(
                id = id,
                personId = personId,
                amountCents = 15_00,
                title = "Sprit",
                category = Category.TRAVEL,
                frequency = Frequency.MONTHLY,
                interval = interval,
                startDate = day,
                endDate = end,
                endCount = endCount,
                mode = BookingMode.AUTOMATIC,
                paused = false,
                processedUntil = day,
                createdAt = now,
            )

        fun loan(id: Long = 1, personId: Long = 1, photo: String? = "/9j/4AAQSkZJRg==", lentOn: LocalDate = day) =
            BackupLoan(
                id = id,
                personId = personId,
                direction = LoanDirection.LENT,
                title = "Bohrmaschine",
                reason = "Regal",
                photo = photo,
                lentOn = lentOn,
                dueOn = lentOn.plusWeeks(2),
                createdAt = now,
            )

        private val now = Fixtures.clock.instant()
    }
}
