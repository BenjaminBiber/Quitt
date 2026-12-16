package io.github.benjaminbiber.quitt.data.repo

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonRepositoryTest {
    private lateinit var db: QuittDatabase
    private lateinit var persons: PersonRepository
    private lateinit var entries: EntryRepository
    private lateinit var orders: StandingOrderRepository

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        persons = RoomPersonRepository(db, Fixtures.clock)
        entries = RoomEntryRepository(db, Fixtures.clock)
        orders = RoomStandingOrderRepository(db, Fixtures.clock)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `Saldo, Anzahl und letzte Buchung je Person stimmen mit der Bildvorlage`() = runTest {
        Fixtures.insertMockup(persons, entries)

        val all = persons.observeAll().first()

        assertThat(all.map { it.person.name }).containsExactly("Jonas Seidl", "Lena Maurer", "Tom Kern").inOrder()
        val (jonas, lena, tom) = all
        assertThat(lena.balance).isEqualTo(Money(96_40))
        assertThat(lena.entryCount).isEqualTo(4)
        assertThat(lena.lastEntryTitle).isEqualTo("Handyvertrag")
        assertThat(lena.lastEntryDate).isEqualTo(LocalDate.of(2026, 12, 15))
        assertThat(jonas.balance).isEqualTo(Money(91_30))
        assertThat(jonas.lastEntryTitle).isEqualTo("Netflix")
        assertThat(jonas.lastEntryDate).isEqualTo(LocalDate.of(2026, 12, 1))
        assertThat(tom.balance).isEqualTo(Money(-39_50))
        assertThat(tom.entryCount).isEqualTo(1)
        assertThat(tom.lastEntryTitle).isEqualTo("Konzertkarte")
    }

    @Test
    fun `Person ohne Buchungen hat Saldo null und keine letzte Buchung`() = runTest {
        val id = persons.create("Anna Vogt")

        val balance = persons.observe(id).first()

        assertThat(balance?.person?.name).isEqualTo("Anna Vogt")
        assertThat(balance?.person?.createdAt).isEqualTo(Fixtures.clock.instant())
        assertThat(balance?.balance).isEqualTo(Money.ZERO)
        assertThat(balance?.entryCount).isEqualTo(0)
        assertThat(balance?.lastEntryTitle).isNull()
        assertThat(balance?.lastEntryDate).isNull()
    }

    @Test
    fun `bei gleichem Datum ist die zuletzt angelegte Buchung die letzte`() = runTest {
        val id = persons.create("Lena Maurer")
        val day = LocalDate.of(2026, 12, 10)
        entries.add(listOf(Fixtures.entry(id, 5_00, "Kaffee", Category.FOOD, day)))
        entries.add(listOf(Fixtures.entry(id, 7_00, "Kuchen", Category.FOOD, day)))
        entries.add(listOf(Fixtures.entry(id, 1_00, "Älter", Category.FOOD, day.minusDays(1))))

        val balance = persons.observe(id).first()

        assertThat(balance?.lastEntryTitle).isEqualTo("Kuchen")
        assertThat(balance?.balance).isEqualTo(Money(13_00))
    }

    @Test
    fun `Saldo folgt neuen und gelöschten Buchungen`() = runTest {
        val id = persons.create("Jonas Seidl")

        persons.observe(id).test {
            assertThat(awaitItem()?.balance).isEqualTo(Money.ZERO)

            val (entryId) = entries.add(listOf(Fixtures.entry(id, 25_00, "Kino", Category.LEISURE, Fixtures.today)))
            assertThat(awaitItem()?.balance).isEqualTo(Money(25_00))

            entries.delete(entryId)
            assertThat(awaitItem()?.balance).isEqualTo(Money.ZERO)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `archivierte Personen erscheinen nur auf Wunsch`() = runTest {
        val id = persons.create("Tom Kern")
        persons.create("Lena Maurer")
        val tom = persons.observe(id).first()!!.person
        persons.update(tom.copy(archived = true))

        assertThat(persons.observeAll().first().map { it.person.name }).containsExactly("Lena Maurer")
        assertThat(persons.observeAll(includeArchived = true).first()).hasSize(2)
    }

    @Test
    fun `gleicher Lookup-Key frischt die Person auf und holt sie aus dem Archiv`() = runTest {
        val first = persons.upsertFromContact(DeviceContact("key-lena", "Lena M.", null, "+49 170 0000001"))
        val person = persons.observe(first).first()!!.person
        persons.update(person.copy(archived = true))

        val second = persons.upsertFromContact(
            DeviceContact("key-lena", "Lena Maurer", "content://fotos/lena", "+49 170 0000002"),
        )

        assertThat(second).isEqualTo(first)
        val refreshed = persons.observe(second).first()!!.person
        assertThat(refreshed.name).isEqualTo("Lena Maurer")
        assertThat(refreshed.photoUri).isEqualTo("content://fotos/lena")
        assertThat(refreshed.phone).isEqualTo("+49 170 0000002")
        assertThat(refreshed.contactLookupKey).isEqualTo("key-lena")
        assertThat(refreshed.archived).isFalse()
        assertThat(refreshed.createdAt).isEqualTo(person.createdAt)
        assertThat(persons.observeAll(includeArchived = true).first()).hasSize(1)
    }

    @Test
    fun `erneutes Auswählen des Kontakts lässt einen selbst vergebenen Namen stehen`() = runTest {
        val id = persons.upsertFromContact(DeviceContact("key-lena", "Lena Maurer", null, null))
        persons.update(persons.observe(id).first()!!.person.copy(name = "Leni", nameEdited = true, archived = true))

        persons.upsertFromContact(DeviceContact("key-lena", "Lena Maurer", null, "+49 170 0000002"))

        val lena = persons.observe(id).first()!!.person
        assertThat(lena.name).isEqualTo("Leni")
        assertThat(lena.nameEdited).isTrue()
        assertThat(lena.archived).isFalse()
    }

    @Test
    fun `verschiedene Lookup-Keys und Personen ohne Kontakt sind verschiedene Personen`() = runTest {
        val lena = persons.upsertFromContact(DeviceContact("key-lena", "Lena Maurer", null, null))
        val jonas = persons.upsertFromContact(DeviceContact("key-jonas", "Jonas Seidl", null, null))
        persons.create("Tom Kern")
        persons.create("Anna Vogt")

        assertThat(lena).isNotEqualTo(jonas)
        assertThat(persons.observeAll().first()).hasSize(4)
    }

    @Test
    fun `Löschen einer Person entfernt ihre Buchungen und Daueraufträge (CASCADE)`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        orders.add(
            NewStandingOrder(
                personId = people.lena,
                amount = Money(12_00),
                title = "Handyvertrag",
                category = Category.SUBSCRIPTION,
                recurrence = Recurrence(LocalDate.of(2026, 1, 15), Frequency.MONTHLY),
                mode = BookingMode.AUTOMATIC,
            ),
        )

        persons.delete(people.lena)

        assertThat(persons.observe(people.lena).first()).isNull()
        assertThat(entries.observeForPerson(people.lena).first()).isEmpty()
        assertThat(orders.observeAll().first()).isEmpty()
        assertThat(entries.observeForPerson(people.jonas).first()).hasSize(2)
    }

    @Test
    fun `Fremdschlüssel sind eingeschaltet`() = runTest {
        val result = runCatching {
            entries.add(listOf(Fixtures.entry(PersonId(4711), 1_00, "Niemand", Category.OTHER, Fixtures.today)))
        }

        assertThat(result.exceptionOrNull()).isInstanceOf(SQLiteConstraintException::class.java)
    }
}
