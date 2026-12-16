package io.github.benjaminbiber.quitt.data.repo

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StandingOrderRepositoryTest {
    private lateinit var db: QuittDatabase
    private lateinit var persons: PersonRepository
    private lateinit var entries: EntryRepository
    private lateinit var orders: StandingOrderRepository
    private var lena = PersonId(0)

    private val dec15 = LocalDate.of(2026, 12, 15)
    private val nov15 = LocalDate.of(2026, 11, 15)
    private val jan15 = LocalDate.of(2027, 1, 15)

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        persons = RoomPersonRepository(db, Fixtures.clock)
        entries = RoomEntryRepository(db, Fixtures.clock)
        orders = RoomStandingOrderRepository(db, Fixtures.clock)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun addPhonePlan(end: RecurrenceEnd = RecurrenceEnd.Never): StandingOrderId {
        lena = persons.create("Lena Maurer")
        return orders.add(
            NewStandingOrder(
                personId = lena,
                amount = Money(12_00),
                title = "Handyvertrag",
                category = Category.SUBSCRIPTION,
                recurrence = Recurrence(LocalDate.of(2026, 1, 15), Frequency.MONTHLY, end = end),
                mode = BookingMode.AUTOMATIC,
            ),
        )
    }

    @Test
    fun `add und get ergeben denselben Dauerauftrag samt Ende`() = runTest {
        for (end in listOf(RecurrenceEnd.Never, RecurrenceEnd.On(LocalDate.of(2027, 6, 30)), RecurrenceEnd.After(5))) {
            val id = addPhonePlan(end)

            val order = orders.get(id)!!

            assertThat(order.recurrence.end).isEqualTo(end)
            assertThat(order.recurrence.start).isEqualTo(LocalDate.of(2026, 1, 15))
            assertThat(order.amount).isEqualTo(Money(12_00))
            assertThat(order.mode).isEqualTo(BookingMode.AUTOMATIC)
            assertThat(order.paused).isFalse()
            assertThat(order.processedUntil).isNull()
            assertThat(order.createdAt).isEqualTo(Fixtures.clock.instant())
        }
        assertThat(orders.observeAll().first()).hasSize(3)
        assertThat(orders.observeForPerson(lena).first()).hasSize(1)
    }

    @Test
    fun `book legt die Buchung an und setzt processedUntil`() = runTest {
        val id = addPhonePlan()

        val entryId = orders.book(id, dec15)

        val entry = entries.get(entryId!!)!!
        assertThat(entry.personId).isEqualTo(lena)
        assertThat(entry.amount).isEqualTo(Money(12_00))
        assertThat(entry.kind).isEqualTo(EntryKind.EXPENSE)
        assertThat(entry.title).isEqualTo("Handyvertrag")
        assertThat(entry.category).isEqualTo(Category.SUBSCRIPTION)
        assertThat(entry.date).isEqualTo(dec15)
        assertThat(entry.occurrenceDate).isEqualTo(dec15)
        assertThat(entry.standingOrderId).isEqualTo(id)
        assertThat(orders.get(id)?.processedUntil).isEqualTo(dec15)
    }

    @Test
    fun `derselbe Termin wird nur einmal gebucht, auch ein früherer nicht mehr`() = runTest {
        val id = addPhonePlan()

        assertThat(orders.book(id, dec15)).isNotNull()
        assertThat(orders.book(id, dec15)).isNull()
        assertThat(orders.book(id, nov15)).isNull()

        assertThat(entries.observeForPerson(lena).first()).hasSize(1)
    }

    @Test
    fun `zwei gleichzeitige book-Aufrufe buchen denselben Termin nur einmal`() = runTest {
        val id = addPhonePlan()

        repeat(20) { round ->
            val occurrence = dec15.plusMonths(round.toLong())
            val results = List(2) { async(Dispatchers.IO) { orders.book(id, occurrence) } }.awaitAll()

            assertThat(results.filterNotNull()).hasSize(1)
        }
        assertThat(entries.observeForPerson(lena).first()).hasSize(20)
    }

    @Test
    fun `der eindeutige Index verhindert eine zweite Buchung desselben Termins`() = runTest {
        val id = addPhonePlan()
        orders.book(id, dec15)
        db.openHelper.writableDatabase.execSQL("UPDATE standing_orders SET processedUntilEpochDay = NULL")

        assertThat(orders.book(id, dec15)).isNull()
        assertThat(entries.observeForPerson(lena).first()).hasSize(1)
        assertThat(orders.get(id)?.processedUntil).isEqualTo(dec15)
    }

    @Test
    fun `book für unbekannten oder pausierten Dauerauftrag liefert null`() = runTest {
        val id = addPhonePlan()
        orders.pause(id)

        assertThat(orders.book(id, dec15)).isNull()
        assertThat(orders.book(StandingOrderId(4711), dec15)).isNull()
        assertThat(orders.get(id)?.paused).isTrue()
        assertThat(entries.observeForPerson(lena).first()).isEmpty()
    }

    @Test
    fun `skip setzt nur processedUntil und nie rückwärts`() = runTest {
        val id = addPhonePlan()

        orders.skip(id, dec15)
        assertThat(orders.get(id)?.processedUntil).isEqualTo(dec15)

        orders.skip(id, nov15)
        assertThat(orders.get(id)?.processedUntil).isEqualTo(dec15)
        assertThat(entries.observeForPerson(lena).first()).isEmpty()
        assertThat(orders.book(id, dec15)).isNull()
    }

    @Test
    fun `resume setzt processedUntil auf gestern, damit Termine aus der Pause verfallen`() = runTest {
        val id = addPhonePlan()
        orders.book(id, nov15)
        orders.pause(id)

        orders.resume(id, Fixtures.today)

        val order = orders.get(id)!!
        assertThat(order.paused).isFalse()
        assertThat(order.processedUntil).isEqualTo(Fixtures.today.minusDays(1))
        assertThat(orders.book(id, dec15)).isNull()
        assertThat(orders.book(id, jan15)).isNotNull()
    }

    @Test
    fun `resume schiebt processedUntil nie zurück`() = runTest {
        val id = addPhonePlan()
        orders.skip(id, jan15)
        orders.pause(id)

        orders.resume(id, Fixtures.today)

        assertThat(orders.get(id)?.processedUntil).isEqualTo(jan15)
    }

    @Test
    fun `resume ohne bisherige Buchung setzt processedUntil auf gestern`() = runTest {
        val id = addPhonePlan()
        orders.pause(id)

        orders.resume(id, Fixtures.today)

        assertThat(orders.get(id)?.processedUntil).isEqualTo(Fixtures.today.minusDays(1))
    }

    @Test
    fun `update ändert keine vorhandenen Buchungen und lässt Pause und processedUntil stehen`() = runTest {
        val id = addPhonePlan()
        val entryId = orders.book(id, dec15)!!
        orders.pause(id)
        val order = orders.get(id)!!

        orders.update(
            order.copy(
                amount = Money(15_00),
                title = "Neuer Tarif",
                recurrence = order.recurrence.copy(end = RecurrenceEnd.After(24)),
                mode = BookingMode.ASK,
                paused = false,
                processedUntil = null,
            ),
        )

        val changed = orders.get(id)!!
        assertThat(changed.amount).isEqualTo(Money(15_00))
        assertThat(changed.title).isEqualTo("Neuer Tarif")
        assertThat(changed.recurrence.end).isEqualTo(RecurrenceEnd.After(24))
        assertThat(changed.mode).isEqualTo(BookingMode.ASK)
        assertThat(changed.paused).isTrue()
        assertThat(changed.processedUntil).isEqualTo(dec15)
        val booked = entries.get(entryId)!!
        assertThat(booked.amount).isEqualTo(Money(12_00))
        assertThat(booked.title).isEqualTo("Handyvertrag")
    }

    @Test
    fun `Löschen eines Dauerauftrags lässt seine Buchungen stehen (SET NULL)`() = runTest {
        val id = addPhonePlan()
        val entryId = orders.book(id, dec15)!!

        orders.observeAll().test {
            assertThat(awaitItem()).hasSize(1)
            orders.delete(id)
            assertThat(awaitItem()).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }

        val entry = entries.get(entryId)!!
        assertThat(entry.standingOrderId).isNull()
        assertThat(entry.occurrenceDate).isEqualTo(dec15)
        assertThat(persons.observe(lena).first()?.balance).isEqualTo(Money(12_00))
    }
}
