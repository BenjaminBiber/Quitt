package io.github.benjaminbiber.quitt.feature.person

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomStandingOrderRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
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
class PersonDetailViewModelTest {
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private val persons by lazy { RoomPersonRepository(db, Fixtures.clock) }
    private val entries by lazy { RoomEntryRepository(db, Fixtures.clock) }
    private val orders by lazy { RoomStandingOrderRepository(db, Fixtures.clock) }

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

    private fun viewModel(id: PersonId) = viewModels.keep(
        PersonDetailViewModel(
            SavedStateHandle(mapOf("personId" to id.value)),
            persons,
            entries,
            orders,
            Fixtures.clock,
        ),
    )

    private suspend fun PersonDetailViewModel.loaded(check: (PersonDetailState.Loaded) -> Boolean = { true }) =
        realTimeout { state.filterIsInstance<PersonDetailState.Loaded>().first(check) }

    private suspend fun PersonDetailViewModel.awaitState(check: (PersonDetailState) -> Boolean) =
        realTimeout { state.first(check) }

    @Test
    fun `Buchungen nach Monaten gruppiert und absteigend sortiert`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val state = viewModel(people.lena).loaded()

        assertThat(state.months.map { it.month })
            .containsExactly(YearMonth.of(2026, 12), YearMonth.of(2026, 11)).inOrder()
        assertThat(state.months[0].entries.map { it.title })
            .containsExactly("Handyvertrag", "Hüttenwochenende", "Rückzahlung").inOrder()
        assertThat(state.months[1].entries.map { it.title }).containsExactly("Festivalticket")
        assertThat(state.person.balance).isEqualTo(Money.of(96, 40))
        assertThat(state.today).isEqualTo(Fixtures.today)
    }

    @Test
    fun `Erinnern nur bei positivem Saldo, Quitt machen bei Saldo ungleich null`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val empty = persons.create("Anna Berg")

        val lena = viewModel(people.lena).loaded()
        val tom = viewModel(people.tom).loaded()
        val anna = viewModel(empty).loaded()

        assertThat(lena.showSettle to lena.showRemind).isEqualTo(true to true)
        assertThat(tom.showSettle to tom.showRemind).isEqualTo(true to false)
        assertThat(anna.showSettle to anna.showRemind).isEqualTo(false to false)
    }

    @Test
    fun `Löschen und Rückgängig stellen die Buchung unverändert wieder her`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val vm = viewModel(people.lena)
        val pizza = vm.loaded().months[0].entries.first { it.title == "Hüttenwochenende" }

        vm.deleteEntry(pizza.id)
        vm.loaded { s -> s.months.flatMap { it.entries }.none { it.id == pizza.id } }
        assertThat(realTimeout { vm.lastDeleted.first { it != null } }).isEqualTo(pizza)

        vm.undoDelete()
        val restored = vm.loaded { s -> s.months.flatMap { it.entries }.any { it.id == pizza.id } }
        assertThat(restored.months.flatMap { it.entries }.single { it.id == pizza.id }).isEqualTo(pizza)
        assertThat(restored.person.balance).isEqualTo(Money.of(96, 40))
        assertThat(vm.lastDeleted.value).isNull()
    }

    @Test
    fun `Umbenennen, Archivieren und Wiederherstellen`() = runTest {
        val lena = persons.create("Lena Maurer")
        val vm = viewModel(lena)
        vm.loaded()

        vm.rename("  Lena Seidl ")
        vm.loaded { it.person.person.name == "Lena Seidl" }
        vm.toggleArchived()
        vm.loaded { it.person.person.archived }
        vm.toggleArchived()
        vm.loaded { !it.person.person.archived }
    }

    @Test
    fun `Umbenennen merkt sich den eigenen Namen, derselbe Name ändert nichts`() = runTest {
        val lena = persons.upsertFromContact(DeviceContact("lena", "Lena Maurer", null, null))
        val vm = viewModel(lena)
        vm.loaded()

        vm.rename("Lena Maurer")
        vm.toggleArchived()
        assertThat(vm.loaded { it.person.person.archived }.person.person.nameEdited).isFalse()

        vm.rename("Leni")
        assertThat(vm.loaded { it.person.person.name == "Leni" }.person.person.nameEdited).isTrue()
    }

    @Test
    fun `Löschen der Person führt zu Gone`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val vm = viewModel(people.lena)
        vm.loaded()

        vm.deletePerson()

        vm.awaitState { it == PersonDetailState.Gone }
        assertThat(persons.observe(people.lena).first()).isNull()
    }

    @Test
    fun `unbekannte Person ergibt Gone`() = runTest {
        viewModel(PersonId(999)).awaitState { it == PersonDetailState.Gone }
    }

    @Test
    fun `am selben Tag kommt die zuletzt angelegte Buchung zuerst`() = runTest {
        val lena = persons.create("Lena Maurer")
        val day = LocalDate.of(2025, 12, 5)
        entries.add(listOf(Fixtures.entry(lena, 1_00, "Erste", Category.FOOD, day)))
        entries.add(listOf(Fixtures.entry(lena, 2_00, "Zweite", Category.FOOD, day)))

        val state = viewModel(lena).loaded()

        assertThat(state.months.single().entries.map { it.title }).containsExactly("Zweite", "Erste").inOrder()
    }

    /** Room arbeitet auf echten Threads: in echter Zeit warten, nicht in der virtuellen von runTest. */
    private suspend fun <T> realTimeout(block: suspend () -> T): T =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT) { block() } }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
