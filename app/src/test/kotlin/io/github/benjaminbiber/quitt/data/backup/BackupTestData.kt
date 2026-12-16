package io.github.benjaminbiber.quitt.data.backup

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderTestData
import java.io.File
import java.time.Clock
import java.time.LocalDate

/** Sicherungsdienst über einer Test-Datenbank, dazu Dateien im Ordner [folder]. */
class BackupTestData(val db: QuittDatabase, private val folder: File, clock: Clock = Fixtures.clock) {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    val data = StandingOrderTestData(db, clock)
    val service = BackupService(
        db,
        BackupDocuments(context),
        CsvExporter(context),
        data.processor,
        StandingOrderNotifier(context),
        clock,
    )

    fun file(name: String): File = File(folder, name)

    fun uri(name: String): Uri = file(name).toUri()

    /** Alle Zeilen aller Tabellen, zum Vergleichen. */
    suspend fun rows(): List<Any> = db.backupDao().run { persons() + entries() + standingOrders() }

    /** Personen der Bildvorlage samt archivierter Person, Kontaktdaten und Daueraufträgen jeder Art. */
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
        return fuel
    }

    companion object {
        private val day = LocalDate.of(2026, 12, 1)

        fun backup(
            persons: List<BackupPerson> = listOf(person()),
            entries: List<BackupEntry> = listOf(entry()),
            orders: List<BackupStandingOrder> = listOf(order()),
        ) = BackupFile(createdAt = now, persons = persons, entries = entries, standingOrders = orders)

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

        private val now = Fixtures.clock.instant()
    }
}
