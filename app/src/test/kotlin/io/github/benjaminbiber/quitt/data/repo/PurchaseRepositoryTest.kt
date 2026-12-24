package io.github.benjaminbiber.quitt.data.repo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseShare
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PurchaseRepositoryTest {
    private lateinit var db: QuittDatabase
    private val today = Fixtures.today
    private val persons by lazy { RoomPersonRepository(db, Fixtures.clock) }
    private val entries by lazy { RoomEntryRepository(db, Fixtures.clock) }
    private val purchases by lazy { RoomPurchaseRepository(db, Fixtures.clock) }

    @Before
    fun setUp() {
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun printer() = purchases.add(NewPurchase(Money(129_00), "Drucker", Category.HOME, today))

    private suspend fun share(id: PurchaseId, name: String, cents: Long) {
        val entry = Fixtures.entry(persons.create(name), cents, "Drucker", Category.HOME, today)
        entries.add(listOf(entry.copy(purchaseId = id)))
    }

    @Test
    fun `anlegen, ändern, löschen, neueste zuerst`() = runTest {
        val id = printer()
        purchases.add(NewPurchase(Money(5_00), "Kohle", Category.GROCERIES, today.minusDays(2)))
        purchases.add(NewPurchase(Money(7_00), "Blumen", Category.GIFT, today))
        assertThat(
            purchases.observeAll().first().map {
                it.title
            },
        ).containsExactly("Blumen", "Drucker", "Kohle").inOrder()

        val printer = checkNotNull(purchases.get(id))
        assertThat(printer.createdAt).isEqualTo(Fixtures.clock.instant())
        purchases.update(printer.copy(title = "Laserdrucker", amount = Money(99_00)))
        assertThat(purchases.get(id)).isEqualTo(printer.copy(title = "Laserdrucker", amount = Money(99_00)))

        purchases.delete(id)
        assertThat(purchases.get(id)).isNull()
    }

    @Test
    fun `aufgeteilt, solange es eine Buchung dazu gibt`() = runTest {
        val id = printer()
        assertThat(purchases.get(id)?.isDistributed).isFalse()
        share(id, "Lena Maurer", 43_00)
        share(id, "Tom Kern", 43_00)
        val shares = listOf(PurchaseShare("Lena Maurer", Money(43_00)), PurchaseShare("Tom Kern", Money(43_00)))
        assertThat(purchases.get(id)?.shares).isEqualTo(shares)
        assertThat(purchases.observeAll().first().single().shares).isEqualTo(shares)

        val people = persons.observeAll().first().map { it.person.id }
        val deleted = checkNotNull(entries.delete(entries.observeForPerson(people[0]).first().single().id))
        assertThat(purchases.get(id)?.isDistributed).isTrue()
        // Mit der Person verschwindet auch ihre Buchung.
        persons.delete(people[1])
        assertThat(purchases.get(id)?.isDistributed).isFalse()

        // „Rückgängig“ stellt auch den Verweis wieder her.
        entries.restore(deleted)
        assertThat(purchases.get(id)?.isDistributed).isTrue()
    }

    @Test
    fun `beim Löschen bleiben die Buchungen`() = runTest {
        val id = printer()
        share(id, "Lena Maurer", 129_00)

        purchases.delete(id)

        val lena = persons.observeAll().first().single()
        assertThat(lena.balance).isEqualTo(Money(129_00))
        assertThat(entries.observeForPerson(lena.person.id).first().single().purchaseId).isNull()
    }
}
