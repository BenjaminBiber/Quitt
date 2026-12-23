package io.github.benjaminbiber.quitt.feature.settle

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SettleViewModelTest {
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private val persons by lazy { RoomPersonRepository(db, Fixtures.clock) }
    private val entries by lazy { RoomEntryRepository(db, Fixtures.clock) }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(id: PersonId, repository: PersonRepository = persons) = viewModels.keep(
        SettleViewModel(SavedStateHandle(mapOf("personId" to id.value)), repository, entries, Fixtures.clock),
    )

    private suspend inline fun <reified T : SettleState> SettleViewModel.await(
        crossinline check: (T) -> Boolean = { true },
    ): T = realTimeout { state.first { it is T && check(it) } as T }

    private suspend fun balance(id: PersonId) = persons.observe(id).first()!!.balance

    private suspend fun repayments(id: PersonId) =
        entries.observeForPerson(id).first().filter { it.kind == EntryKind.REPAYMENT && it.date == Fixtures.today }

    private fun SettleViewModel.type(text: String) = text.forEach {
        press(if (it == ',') AmountKey.Comma else AmountKey.Digit(it.digitToInt()))
    }

    @Test
    fun `voller Saldo ist vorbelegt, ergibt null und zeigt Quitt`() = runTest {
        val lena = Fixtures.insertMockup(persons, entries).lena
        val vm = viewModel(lena)
        val input = vm.await<SettleState.Input>()
        assertThat(input.paid).isEqualTo(Money.of(96, 40))
        assertThat(input.date).isEqualTo(Fixtures.today)

        vm.book("Rückzahlung", "Rückzahlung über Lena")

        assertThat(vm.await<SettleState.Settled>().last.balance).isEqualTo(Money.of(96, 40))
        assertThat(balance(lena)).isEqualTo(Money.ZERO)
        val entry = repayments(lena).single()
        assertThat(entry.amount).isEqualTo(Money.of(-96, 40))
        assertThat(entry.title).isEqualTo("Rückzahlung")
        assertThat(entry.category).isEqualTo(Category.OTHER)
    }

    @Test
    fun `andere Richtung, ich zahle alles zurück`() = runTest {
        val tom = Fixtures.insertMockup(persons, entries).tom
        val vm = viewModel(tom)
        assertThat(vm.await<SettleState.Input>().paid).isEqualTo(Money.of(39, 50))

        vm.book("PayPal", "PayPal über Lena")

        vm.await<SettleState.Settled>()
        assertThat(balance(tom)).isEqualTo(Money.ZERO)
        assertThat(repayments(tom).single().amount).isEqualTo(Money.of(39, 50))
    }

    @Test
    fun `Teilbetrag verringert den Saldo und schließt die Seite, in beide Richtungen`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        listOf(people.lena to Money.of(76, 40), people.tom to Money.of(-19, 50)).forEach { (id, rest) ->
            val vm = viewModel(id)
            vm.await<SettleState.Input>()
            vm.selectPartial(true)
            vm.type("20")
            assertThat(vm.await<SettleState.Input>().remaining).isEqualTo(rest.abs())

            vm.book("Bar", "Bar über Lena")

            vm.await<SettleState.Closed>()
            assertThat(balance(id)).isEqualTo(rest)
        }
    }

    @Test
    fun `Teilbetrag in voller Höhe zeigt ebenfalls Quitt`() = runTest {
        val vm = viewModel(Fixtures.insertMockup(persons, entries).lena)
        vm.await<SettleState.Input>()
        vm.selectPartial(true)
        vm.type("96,4")
        vm.book("Bar", "Bar über Lena")
        vm.await<SettleState.Settled>()
    }

    @Test
    fun `mehr als der Saldo und null lassen sich nicht buchen`() = runTest {
        val lena = Fixtures.insertMockup(persons, entries).lena
        val vm = viewModel(lena)
        vm.await<SettleState.Input>()
        vm.selectPartial(true)
        assertThat(vm.await<SettleState.Input>().canBook).isFalse()
        vm.book("Bar", "Bar über Lena")

        vm.type("96,41")
        val input = vm.await<SettleState.Input>()
        assertThat(input.tooMuch to input.canBook).isEqualTo(true to false)
        vm.book("Bar", "Bar über Lena")

        assertThat(vm.state.value).isEqualTo(input)
        assertThat(repayments(lena)).isEmpty()
    }

    @Test
    fun `doppeltes Antippen bucht nur einmal`() = runTest {
        val lena = Fixtures.insertMockup(persons, entries).lena
        val vm = viewModel(lena)
        vm.await<SettleState.Input>()
        vm.book("Bar", "Bar über Lena")
        vm.book("Bar", "Bar über Lena")
        vm.await<SettleState.Settled>()
        assertThat(repayments(lena)).hasSize(1)
    }

    @Test
    fun `Saldo unmittelbar vor dem Buchen geändert, Hinweis statt falscher Buchung`() = runTest {
        val lena = Fixtures.insertMockup(persons, entries).lena
        val old = persons.observe(lena).first()
        // Die Seite kennt nur den alten Saldo; erst das Nachlesen beim Buchen liefert den neuen.
        val stale = object : PersonRepository by persons {
            private var first = true

            override fun observe(id: PersonId): Flow<PersonBalance?> =
                if (first) flowOf(old).also { first = false } else persons.observe(id)
        }
        val vm = viewModel(lena, stale)
        vm.await<SettleState.Input>()
        entries.add(listOf(Fixtures.entry(lena, 10_00, "Kino", Category.LEISURE, Fixtures.today)))

        vm.book("Bar", "Bar über Lena")

        val input = vm.await<SettleState.Input> { it.balanceChanged }
        assertThat(input.paid).isEqualTo(Money.of(106, 40))
        assertThat(repayments(lena)).isEmpty()
    }

    @Test
    fun `neuer Saldo behält einen passenden Teilbetrag und verwirft einen zu hohen`() {
        val input = SettleSamples.input(partial = "20")
        assertThat(input.withBalance(Money.of(50)).paid).isEqualTo(Money.of(20))
        assertThat(input.withBalance(Money.of(15)).paid).isEqualTo(Money.of(15))
        assertThat(input.withBalance(Money.of(-50)).paid).isEqualTo(Money.of(50))
        assertThat(input.withBalance(input.balance).balanceChanged).isFalse()
    }

    @Test
    fun `Lena zahlt für sich und Jonas alles`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val vm = viewModel(people.lena)
        // Tom steht nicht zur Wahl: Ihm schulde ich etwas.
        assertThat(vm.await<SettleState.Input>().people.map { it.id }).containsExactly(people.jonas)

        vm.toggleOther(people.jonas)
        assertThat(vm.await<SettleState.Input>().total).isEqualTo(Money.of(187, 70))
        vm.book("Bar", "Bar über Lena")

        val last = vm.await<SettleState.Settled>().last
        assertThat(last.settledNames).containsExactly("Lena", "Jonas").inOrder()
        assertThat(last.settledBalance).isEqualTo(Money.of(187, 70))
        assertThat(balance(people.lena)).isEqualTo(Money.ZERO)
        assertThat(balance(people.jonas)).isEqualTo(Money.ZERO)
        assertThat(repayments(people.lena).single().title).isEqualTo("Bar")
        assertThat(repayments(people.jonas).single().title).isEqualTo("Bar über Lena")
    }

    @Test
    fun `Lena zahlt von Jonas nur einen Teil`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val vm = viewModel(people.lena)
        vm.await<SettleState.Input>()
        vm.toggleOther(people.jonas)
        vm.typeOther(people.jonas, "50")

        vm.book("Bar", "Bar über Lena")

        assertThat(vm.await<SettleState.Settled>().last.settledNames).containsExactly("Lena")
        assertThat(balance(people.lena)).isEqualTo(Money.ZERO)
        assertThat(balance(people.jonas)).isEqualTo(Money.of(41, 30))
    }

    @Test
    fun `auch ich kann Tom Geld für jemand anderen mitgeben`() = runTest {
        val tom = Fixtures.insertMockup(persons, entries).tom
        val anna = persons.create("Anna Berg")
        entries.add(listOf(Fixtures.entry(anna, -10_00, "Kino", Category.LEISURE, Fixtures.today)))
        val vm = viewModel(tom)
        vm.await<SettleState.Input> { it.people.isNotEmpty() }
        vm.toggleOther(anna)

        vm.book("Bar", "Bar über Tom")

        vm.await<SettleState.Settled>()
        assertThat(balance(tom) to balance(anna)).isEqualTo(Money.ZERO to Money.ZERO)
    }

    @Test
    fun `zu viel oder null für Jonas sperrt das Buchen, wieder abgewählt geht es`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val vm = viewModel(people.lena)
        vm.await<SettleState.Input>()
        vm.toggleOther(people.jonas)
        listOf("91,31", "0").forEach {
            vm.typeOther(people.jonas, it)
            assertThat(vm.await<SettleState.Input>().canBook).isFalse()
            vm.book("Bar", "Bar über Lena")
        }
        assertThat(repayments(people.lena) + repayments(people.jonas)).isEmpty()

        vm.toggleOther(people.jonas)
        assertThat(vm.await<SettleState.Input>().canBook).isTrue()
    }

    @Test
    fun `Saldo von Jonas unmittelbar vor dem Buchen geändert, nichts wird gebucht`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val old = persons.observeAll().first()
        val stale = object : PersonRepository by persons {
            private var first = true

            override fun observeAll(includeArchived: Boolean): Flow<List<PersonBalance>> =
                if (first) flowOf(old).also { first = false } else persons.observeAll(includeArchived)
        }
        val vm = viewModel(people.lena, stale)
        vm.await<SettleState.Input>()
        vm.toggleOther(people.jonas)
        entries.add(listOf(Fixtures.entry(people.jonas, 10_00, "Kino", Category.LEISURE, Fixtures.today)))

        vm.book("Bar", "Bar über Lena")

        val input = vm.await<SettleState.Input> { it.othersChanged }
        assertThat(input.others.single().paid).isEqualTo(Money.of(101, 30))
        assertThat(repayments(people.lena) + repayments(people.jonas)).isEmpty()
    }

    @Test
    fun `Zahlungsart lässt sich abwählen, Datum liegt nie in der Zukunft`() = runTest {
        val vm = viewModel(Fixtures.insertMockup(persons, entries).lena)
        vm.await<SettleState.Input>()
        vm.toggleMethod(SettleMethod.CASH)
        assertThat(vm.await<SettleState.Input>().method).isEqualTo(SettleMethod.CASH)
        vm.toggleMethod(SettleMethod.CASH)
        assertThat(vm.await<SettleState.Input>().method).isNull()
        vm.selectDate(Fixtures.today.minusDays(3))
        assertThat(vm.await<SettleState.Input>().date).isEqualTo(Fixtures.today.minusDays(3))
        vm.selectDate(Fixtures.today.plusDays(1))
        assertThat(vm.await<SettleState.Input>().date).isEqualTo(Fixtures.today)
    }

    @Test
    fun `ohne offenen Saldo oder ohne Person geht es gleich zurück`() = runTest {
        viewModel(persons.create("Anna Berg")).await<SettleState.Closed>()
        viewModel(PersonId(999)).await<SettleState.Closed>()
    }

    /** Room arbeitet auf echten Threads: in echter Zeit warten, nicht in der virtuellen von runTest. */
    private suspend fun <T> realTimeout(block: suspend () -> T): T =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT) { block() } }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
