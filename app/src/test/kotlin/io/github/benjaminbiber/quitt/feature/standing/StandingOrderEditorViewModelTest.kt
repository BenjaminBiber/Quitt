package io.github.benjaminbiber.quitt.feature.standing

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.standing.MutableClock
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderTestData
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class StandingOrderEditorViewModelTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val clock = MutableClock(today.atTime(LocalTime.of(10, 0)))
    private lateinit var db: QuittDatabase
    private lateinit var data: StandingOrderTestData
    private var tom = PersonId(0)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        data = StandingOrderTestData(db, clock)
        tom = runBlocking { data.tom() }
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(order: StandingOrderId? = null, person: PersonId? = null) = StandingOrderEditorViewModel(
        persons = data.persons,
        orders = data.orders,
        processor = data.processor,
        notifier = StandingOrderNotifier(ApplicationProvider.getApplicationContext()),
        clock = clock,
        orderId = order,
        personId = person,
        categoryName = { it.name },
    )

    private suspend fun StandingOrderEditorViewModel.await(check: (StandingOrderEditorState) -> Boolean) =
        withTimeout(5_000) {
            while (!check(state)) delay(5)
            state
        }

    private suspend fun entries() = data.entries.observeForPerson(tom).first()

    @Test
    fun `neuer Auftrag mit Start in der Vergangenheit nennt und bucht die vergangenen Termine`() = runBlocking<Unit> {
        val vm = viewModel(person = tom)
        vm.change {
            copy(
                amount = AmountInput("15"),
                title = "Sprit",
                category = Category.TRAVEL,
                recurrence = recurrence.copy(start = LocalDate.of(2026, 9, 16)),
            )
        }
        assertThat(vm.state.pastDue).isEqualTo(3)
        assertThat(vm.state.upcoming).containsExactly(
            today,
            LocalDate.of(2027, 1, 16),
            LocalDate.of(2027, 2, 16),
        ).inOrder()

        vm.save()
        vm.save()
        vm.await { it.status == StandingEditorStatus.SAVED }

        // Drei vergangene und der heutige Termin, jeder genau einmal.
        assertThat(entries().map { it.date }).containsExactly(
            today,
            LocalDate.of(2026, 11, 16),
            LocalDate.of(2026, 10, 16),
            LocalDate.of(2026, 9, 16),
        )
        assertThat(data.orders.observeAll().first().single().amount).isEqualTo(Money(15_00))
    }

    @Test
    fun `Vorher fragen bucht nichts, sondern wartet`() = runBlocking<Unit> {
        val vm = viewModel(person = tom)
        vm.change { copy(amount = AmountInput("15"), owedToMe = false, mode = BookingMode.ASK) }

        vm.save()
        vm.await { it.status == StandingEditorStatus.SAVED }

        assertThat(entries()).isEmpty()
        val pending = data.processor.observePending().first().single()
        assertThat(pending.date).isEqualTo(today)
        assertThat(pending.order.amount).isEqualTo(Money(-15_00))
    }

    @Test
    fun `Ändern gilt ab dem nächsten Termin, schon Gebuchtes bleibt`() = runBlocking<Unit> {
        val id = data.addFuel(tom, start = LocalDate.of(2026, 11, 16))
        data.processor.run()
        val vm = viewModel(order = id)
        vm.await { it.status == StandingEditorStatus.READY }
        assertThat(vm.state.pastDue).isEqualTo(0)
        assertThat(vm.state.upcoming.first()).isEqualTo(LocalDate.of(2027, 1, 16))

        vm.change { copy(amount = AmountInput("20")) }
        vm.save()
        vm.await { it.status == StandingEditorStatus.SAVED }

        assertThat(entries().map { it.amount }).containsExactly(Money(15_00), Money(15_00))
        val order = data.orders.get(id)!!
        assertThat(order.amount).isEqualTo(Money(20_00))
        assertThat(order.processedUntil).isEqualTo(today)
    }

    @Test
    fun `Pausieren und Fortsetzen lässt verpasste Termine verfallen`() = runBlocking<Unit> {
        val id = data.addFuel(tom, start = LocalDate.of(2026, 12, 1))
        data.processor.run()
        val vm = viewModel(order = id)
        vm.await { it.status == StandingEditorStatus.READY }

        vm.pause()
        vm.await { it.paused }
        clock.now = LocalDate.of(2027, 3, 10).atTime(LocalTime.of(10, 0))
        data.processor.run()
        vm.resume()
        vm.await { !it.paused }
        data.processor.run()

        // Nur der Termin vor der Pause; Januar bis März sind verfallen.
        assertThat(entries().map { it.date }).containsExactly(LocalDate.of(2026, 12, 1))
        assertThat(data.orders.get(id)?.processedUntil).isEqualTo(LocalDate.of(2027, 3, 9))
    }

    @Test
    fun `Löschen behält die gebuchten Einträge`() = runBlocking<Unit> {
        val id = data.addFuel(tom, start = LocalDate.of(2026, 12, 1))
        data.processor.run()
        val vm = viewModel(order = id)
        vm.await { it.status == StandingEditorStatus.READY }

        vm.delete()
        vm.await { it.status == StandingEditorStatus.DELETED }

        assertThat(data.orders.get(id)).isNull()
        assertThat(entries()).hasSize(1)
    }

    @Test
    fun `gelöschter Auftrag wird gemeldet`() = runBlocking<Unit> {
        viewModel(order = StandingOrderId(999)).await { it.status == StandingEditorStatus.MISSING }
    }
}
