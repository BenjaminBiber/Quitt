package io.github.benjaminbiber.quitt.feature.picker

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.contacts.FakeContactsSource
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class PersonPickerViewModelTest {
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private lateinit var persons: PersonRepository
    private val source = FakeContactsSource(
        contacts = listOf(
            DeviceContact("zoe", "Zoë Brückner", null, "+49 151 2345678"),
            DeviceContact("lena", "Lena Maurer", null, "0160 1111111"),
            DeviceContact("anna", "Anna Vogt", null, null),
        ),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = inMemoryDatabase()
        persons = RoomPersonRepository(db, Fixtures.clock)
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel() = viewModels.keep(PersonPickerViewModel(persons, source)).also { it.loadContacts() }

    private suspend fun PersonPickerViewModel.settled(check: (PersonPickerUiState) -> Boolean = { true }) =
        state.filter { it.items.isNotEmpty() || it.recent.isNotEmpty() || it.createName != null }.filter(check).first()

    @Test
    fun `Suche findet Namen ohne Groß- und Kleinschreibung und Akzente`() = runTest {
        val vm = viewModel()

        vm.onQueryChange("ZOE BRUCK")

        assertThat(vm.settled { it.query == "ZOE BRUCK" }.items.map { it.name }).containsExactly("Zoë Brückner")
    }

    @Test
    fun `Suche findet Nummern`() = runTest {
        val vm = viewModel()

        vm.onQueryChange("0151 234")

        assertThat(vm.settled { it.query == "0151 234" }.items.map { it.name }).containsExactly("Zoë Brückner")
    }

    @Test
    fun `ohne Treffer wird angeboten, die Person anzulegen`() = runTest {
        val vm = viewModel()

        vm.onQueryChange("Jonas ")

        val state = vm.settled { it.query == "Jonas " }
        assertThat(state.items).isEmpty()
        assertThat(state.createName).isEqualTo("Jonas")
    }

    @Test
    fun `Mehrfachauswahl liefert alle IDs an den Aufrufer`() = runTest {
        val tom = persons.create("Tom Kern")
        val vm = viewModel()
        val items = vm.settled { s -> s.items.size == 4 }.items

        items.filter { it.name != "Anna Vogt" }.forEach { vm.onItemClick(it, multiple = true) }
        assertThat(vm.finished.value).isNull()
        vm.confirm()

        val ids = vm.finished.filterNotNull().first()
        assertThat(ids).hasSize(3)
        assertThat(ids).contains(tom)
        val names = persons.observeAll().first().map { it.person.name }
        assertThat(names).containsExactly("Lena Maurer", "Tom Kern", "Zoë Brückner")
    }

    @Test
    fun `erneutes Tippen hebt die Auswahl wieder auf`() = runTest {
        val vm = viewModel()
        val lena = vm.settled().items.first { it.name == "Lena Maurer" }

        vm.onItemClick(lena, multiple = true)
        assertThat(vm.settled { it.selected.isNotEmpty() }.selected).containsExactly(lena)
        vm.onItemClick(lena, multiple = true)

        assertThat(vm.settled { it.selected.isEmpty() }.selected).isEmpty()
    }

    @Test
    fun `Auswählen leert die Suche, Abwählen nicht`() = runTest {
        val vm = viewModel()
        vm.onQueryChange("zoe")
        val zoe = vm.settled { it.query == "zoe" }.items.single()

        vm.onItemClick(zoe, multiple = true)
        val picked = vm.settled { it.query.isEmpty() }
        assertThat(picked.selected).containsExactly(zoe)
        assertThat(picked.items).hasSize(3)

        vm.onQueryChange("anna")
        vm.onItemClick(zoe, multiple = true)
        assertThat(vm.settled { it.selected.isEmpty() }.query).isEqualTo("anna")
    }

    @Test
    fun `ohne Mehrfachauswahl schließt der erste Tipp`() = runTest {
        val vm = viewModel()
        val lena = vm.settled().items.first { it.name == "Lena Maurer" }

        vm.onItemClick(lena, multiple = false)

        assertThat(vm.finished.filterNotNull().first()).hasSize(1)
    }

    @Test
    fun `zweimal derselbe Kontakt ergibt eine Person`() = runTest {
        val first = viewModel()
        first.onItemClick(first.settled().items.first { it.name == "Lena Maurer" }, multiple = false)
        val lenaId = first.finished.filterNotNull().first().single()

        source.picked = DeviceContact("lena", "Lena Maurer", null, null)
        val second = viewModel()
        second.onSystemPick(Uri.parse("content://com.android.contacts/contacts/lookup/lena"), multiple = false)

        assertThat(second.finished.filterNotNull().first()).containsExactly(lenaId)
        assertThat(persons.observeAll().first()).hasSize(1)
    }

    @Test
    fun `Kontakt, der schon Person ist, erscheint nur einmal`() = runTest {
        persons.upsertFromContact(DeviceContact("lena", "Lena Maurer", null, null))
        val vm = viewModel()

        val names = vm.settled { it.items.size == 3 }.items.map { it.name }

        assertThat(names.count { it == "Lena Maurer" }).isEqualTo(1)
    }

    @Test
    fun `Zuletzt zeigt Personen mit der jüngsten Buchung und nicht noch einmal unter Alle`() = runTest {
        val people = Fixtures.insertMockup(persons, RoomEntryRepository(db, Fixtures.clock))
        val vm = viewModel()

        val state = vm.settled { it.recent.size == 3 }

        assertThat(state.recent.map { it.name }).containsExactly("Lena Maurer", "Jonas Seidl", "Tom Kern").inOrder()
        assertThat(state.items.filterIsInstance<PickerItem.Existing>().map { it.id }).doesNotContain(people.lena)
    }

    @Test
    fun `ohne Berechtigung lassen sich Systemauswahl und Name nutzen`() = runTest {
        source.permission = false
        source.picked = DeviceContact("tom", "Tom Kern", null, null)
        val vm = viewModel()

        vm.onSystemPick(Uri.parse("content://com.android.contacts/contacts/lookup/tom"), multiple = true)
        vm.createNamed("Jonas Seidl", multiple = true)
        vm.state.first { it.selected.size == 2 }
        vm.confirm()

        assertThat(vm.finished.filterNotNull().first()).hasSize(2)
        val all = persons.observeAll().first().map { it.person }
        assertThat(all.map { it.name }).containsExactly("Jonas Seidl", "Tom Kern")
        assertThat(all.first { it.name == "Tom Kern" }.contactLookupKey).isEqualTo("tom")
    }
}
