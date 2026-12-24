package io.github.benjaminbiber.quitt.demo

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomLoanRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPurchaseRepository
import io.github.benjaminbiber.quitt.data.repo.RoomStandingOrderRepository
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class DemoDataTest {
    private lateinit var db: QuittDatabase

    @Before
    fun setUp() {
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() = db.close()

    private fun demo(clock: Clock): DemoData {
        val persons = RoomPersonRepository(db, clock)
        val orders = RoomStandingOrderRepository(db, clock)
        return DemoData(
            context = ApplicationProvider.getApplicationContext(),
            persons = persons,
            entries = RoomEntryRepository(db, clock),
            orders = orders,
            processor = StandingOrderProcessor(orders, persons, clock),
            loans = RoomLoanRepository(db, clock),
            purchases = RoomPurchaseRepository(db, clock),
            clock = clock,
        )
    }

    private suspend fun balances(clock: Clock) =
        RoomPersonRepository(db, clock).observeAll().first().associate { it.person.name to it.balance }

    private val mockup = mapOf(
        "Lena Maurer" to Money.of(96, 40),
        "Jonas Seidl" to Money.of(91, 30),
        "Tom Kern" to Money.of(-39, 50),
        "Anna Roth" to Money.ZERO,
    )

    @Test
    fun `ergibt die Salden der Bildvorlage und eine offene Nachfrage`() = runBlocking<Unit> {
        val message = demo(Fixtures.clock).load()

        assertThat(message).isEqualTo("Beispieldaten sind drin.")
        assertThat(balances(Fixtures.clock)).containsExactlyEntriesIn(mockup)
        val orders = RoomStandingOrderRepository(db, Fixtures.clock)
        assertThat(orders.observeAll().first()).hasSize(5)
        val pending = StandingOrderProcessor(orders, RoomPersonRepository(db, Fixtures.clock), Fixtures.clock)
            .observePending().first()
        assertThat(pending.map { it.order.title }).containsExactly("Sprit zur Arbeit")
        val open = RoomLoanRepository(db, Fixtures.clock).observeOpen().first()
        assertThat(open.map { it.title }).containsExactly("Zelt", "Roman", "Bohrmaschine")
        val purchases = RoomPurchaseRepository(db, Fixtures.clock).observeAll().first()
        assertThat(purchases.map { it.title }).containsExactly("Raclette-Abend", "Drucker", "Grillkohle")
    }

    @Test
    fun `stimmt auch am Monatsersten und am Monatsletzten`() = runBlocking<Unit> {
        listOf(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), LocalDate.of(2028, 2, 29)).forEach { day ->
            val clock = Clock.fixed(day.atTime(12, 0).atZone(Fixtures.zone).toInstant(), Fixtures.zone)
            withContext(Dispatchers.IO) { db.clearAllTables() }

            demo(clock).load()

            assertThat(balances(clock)).containsExactlyEntriesIn(mockup)
        }
    }

    @Test
    fun `lässt vorhandene Daten in Ruhe`() = runBlocking<Unit> {
        RoomPersonRepository(db, Fixtures.clock).create("Mia Roth")

        val message = demo(Fixtures.clock).load()

        assertThat(message).isEqualTo("Beispieldaten gibt es nur für eine leere App.")
        assertThat(balances(Fixtures.clock).keys).containsExactly("Mia Roth")
    }
}
