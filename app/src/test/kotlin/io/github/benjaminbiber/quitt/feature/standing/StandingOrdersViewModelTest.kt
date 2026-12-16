package io.github.benjaminbiber.quitt.feature.standing

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.standing.StandingOrderActionHandler
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderTestData
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class StandingOrdersViewModelTest {
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private lateinit var data: StandingOrderTestData
    private lateinit var ids: Map<String, StandingOrderId>

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        data = StandingOrderTestData(db, Fixtures.clock)
        ids = runBlocking { StandingSamples.insert(data.persons, data.orders) }
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel() = viewModels.keep(
        StandingOrdersViewModel(
            orders = data.orders,
            persons = data.persons,
            processor = data.processor,
            actions = StandingOrderActionHandler(
                data.orders,
                data.processor,
                StandingOrderNotifier(ApplicationProvider.getApplicationContext()),
            ),
            clock = Fixtures.clock,
        ),
    )

    private suspend fun StandingOrdersViewModel.content(
        check: (StandingOrdersState.Content) -> Boolean = { true },
    ): StandingOrdersState.Content = withContext(Dispatchers.Default) {
        withTimeout(TIMEOUT) { state.filterIsInstance<StandingOrdersState.Content>().first(check) }
    }

    @Test
    fun `Monatssumme der Beispieldaten ist 11,49 € und Nachfragen zählen nicht mit`() = runBlocking<Unit> {
        val state = viewModel().content()

        assertThat(state.monthly).isEqualTo(Money(11_49))
    }

    @Test
    fun `Gruppen nach Modus, sortiert nach dem nächsten Termin`() = runBlocking<Unit> {
        val state = viewModel().content()

        assertThat(state.automatic.map { it.order.title })
            .containsExactly("Netflix", "Handyvertrag", "Garage", "Vereinsbeitrag").inOrder()
        assertThat(state.automatic.map { it.date }).containsExactly(
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 1, 15),
            LocalDate.of(2027, 1, 31),
            LocalDate.of(2027, 3, 3),
        ).inOrder()
        assertThat(state.automatic.first().personName).isEqualTo("Jonas")
        assertThat(state.ask.map { it.order.title }).containsExactly("Sprit zur Arbeit")
        assertThat(state.pending.single().date).isEqualTo(Fixtures.today)
        assertThat(state.paused).isEmpty()
        assertThat(state.ended).isEmpty()
    }

    @Test
    fun `Pausierte und beendete stehen für sich und zählen nicht zur Summe`() = runBlocking<Unit> {
        data.orders.pause(ids.getValue("Handyvertrag"))
        val tom = data.tom()
        data.addFuel(
            tom,
            start = LocalDate.of(2026, 1, 5),
            title = "Parkplatz",
            end = RecurrenceEnd.After(3),
        )

        val state = viewModel().content { it.paused.isNotEmpty() && it.ended.isNotEmpty() }

        assertThat(state.paused.map { it.order.title }).containsExactly("Handyvertrag")
        assertThat(state.ended.map { it.order.title }).containsExactly("Parkplatz")
        assertThat(state.ended.single().date).isEqualTo(LocalDate.of(2026, 3, 5))
        // Netflix 4,49 € + Vereinsbeitrag 60,00 € / 12 − Garage 10,00 €
        assertThat(state.monthly).isEqualTo(Money(-51))
    }

    @Test
    fun `Buchen wirkt sofort und der Termin verschwindet`() = runBlocking<Unit> {
        val vm = viewModel()
        val pending = vm.content().pending.single()

        vm.answer(pending, book = true)

        vm.content { it.pending.isEmpty() }
        val booked = data.entries.observeForPerson(pending.person.id).first()
        assertThat(booked.single { it.title == "Sprit zur Arbeit" }.amount).isEqualTo(Money(15_00))
    }

    @Test
    fun `Überspringen wirkt sofort ohne Buchung und zweimal Antippen bucht nichts`() = runBlocking<Unit> {
        val vm = viewModel()
        val pending = vm.content().pending.single()

        vm.answer(pending, book = false)
        vm.answer(pending, book = true)

        vm.content { it.pending.isEmpty() }
        assertThat(data.entries.observeForPerson(pending.person.id).first()).isEmpty()
        assertThat(data.orders.get(pending.order.id)?.processedUntil).isEqualTo(Fixtures.today)
        assertThat(pending.order.mode).isEqualTo(BookingMode.ASK)
    }

    @Test
    fun `ohne Aufträge ist die Seite leer`() = runBlocking<Unit> {
        ids.values.forEach { data.orders.delete(it) }

        val state = withContext(Dispatchers.Default) {
            withTimeout(TIMEOUT) { viewModel().state.first { it == StandingOrdersState.Empty } }
        }

        assertThat(state).isEqualTo(StandingOrdersState.Empty)
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
