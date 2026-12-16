package io.github.benjaminbiber.quitt.data.repo

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntryRepositoryTest {
    private lateinit var db: QuittDatabase
    private lateinit var persons: PersonRepository
    private lateinit var entries: EntryRepository

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        persons = RoomPersonRepository(db, Fixtures.clock)
        entries = RoomEntryRepository(db, Fixtures.clock)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `Buchungen einer Person kommen neueste zuerst`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)

        val titles = entries.observeForPerson(people.lena).first().map { it.title }

        assertThat(
            titles,
        ).containsExactly("Handyvertrag", "Hüttenwochenende", "Rückzahlung", "Festivalticket").inOrder()
    }

    @Test
    fun `add legt alle Buchungen an und liefert die IDs in Reihenfolge`() = runTest {
        val lena = persons.create("Lena Maurer")
        val split = SplitInfo("pizza", Money(60_00), 3)

        val ids = entries.add(
            listOf(
                Fixtures.entry(lena, 20_00, "Pizza", Category.FOOD, Fixtures.today, split = split),
                Fixtures.entry(lena, 5_00, "Getränke", Category.FOOD, Fixtures.today),
            ),
        )

        assertThat(ids).hasSize(2)
        val pizza = entries.get(ids[0])!!
        assertThat(pizza.title).isEqualTo("Pizza")
        assertThat(pizza.split).isEqualTo(split)
        assertThat(pizza.createdAt).isEqualTo(Fixtures.clock.instant())
        assertThat(entries.get(ids[1])?.split).isNull()
    }

    @Test
    fun `add ist eine Transaktion`() = runTest {
        val lena = persons.create("Lena Maurer")
        val missing = PersonId(4711)

        val result = runCatching {
            entries.add(
                listOf(
                    Fixtures.entry(lena, 20_00, "Pizza", Category.FOOD, Fixtures.today),
                    Fixtures.entry(missing, 20_00, "Pizza", Category.FOOD, Fixtures.today),
                ),
            )
        }

        assertThat(result.isFailure).isTrue()
        assertThat(entries.observeForPerson(lena).first()).isEmpty()
    }

    @Test
    fun `observeBetween schließt beide Grenzen ein`() = runTest {
        Fixtures.insertMockup(persons, entries)

        val december = entries.observeBetween(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15)).first()

        assertThat(december.map { it.title })
            .containsExactly("Handyvertrag", "Hüttenwochenende", "Rückzahlung", "Netflix").inOrder()
    }

    @Test
    fun `update ändert die Buchung`() = runTest {
        val lena = persons.create("Lena Maurer")
        val (id) = entries.add(listOf(Fixtures.entry(lena, 20_00, "Pizza", Category.FOOD, Fixtures.today)))
        val entry = entries.get(id)!!

        entries.update(entry.copy(amount = Money(-30_00), kind = EntryKind.REPAYMENT, title = "Bar zurück"))

        val changed = entries.get(id)!!
        assertThat(changed.amount).isEqualTo(Money(-30_00))
        assertThat(changed.kind).isEqualTo(EntryKind.REPAYMENT)
        assertThat(changed.title).isEqualTo("Bar zurück")
    }

    @Test
    fun `delete und restore ergeben denselben Datensatz`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val original = entries.observeForPerson(people.lena).first().first { it.title == "Hüttenwochenende" }

        entries.observeForPerson(people.lena).test {
            assertThat(awaitItem()).contains(original)

            val deleted = entries.delete(original.id)
            assertThat(deleted).isEqualTo(original)
            assertThat(awaitItem()).doesNotContain(original)
            assertThat(entries.get(original.id)).isNull()

            entries.restore(deleted!!)
            assertThat(awaitItem()).contains(original)
            cancelAndIgnoreRemainingEvents()
        }
        assertThat(entries.get(original.id)).isEqualTo(original)
        assertThat(persons.observe(people.lena).first()?.balance).isEqualTo(Money(96_40))
    }

    @Test
    fun `delete einer unbekannten Buchung liefert null`() = runTest {
        assertThat(entries.delete(EntryId(4711))).isNull()
    }
}
