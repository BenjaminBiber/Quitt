package io.github.benjaminbiber.quitt.feature.overview

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomLoanRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.settings.DataStoreSettingsRepository
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import io.github.benjaminbiber.quitt.ui.components.GalleryPeople
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class OverviewViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var database: QuittDatabase
    private val persons get() = RoomPersonRepository(database, Fixtures.clock)
    private val entries get() = RoomEntryRepository(database, Fixtures.clock)
    private val loans get() = RoomLoanRepository(database, Fixtures.clock)
    private val settingsFile get() = File(folder.root, "settings.preferences_pb")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = inMemoryDatabase()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun settingsIn(scope: CoroutineScope) =
        DataStoreSettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { settingsFile }))

    private fun TestScope.viewModel(scope: CoroutineScope = backgroundScope) =
        OverviewViewModel(persons, loans, settingsIn(scope), Fixtures.clock)

    private suspend fun OverviewViewModel.content() = state.filterIsInstance<OverviewState.Content>().first()

    private fun OverviewState.Content.names() = open.map { it.person.name }

    @Test
    fun `ohne Personen ist die Übersicht leer`() = runTest {
        val viewModel = viewModel()

        assertThat(viewModel.state.first { it != OverviewState.Loading }).isEqualTo(OverviewState.Empty)
    }

    @Test
    fun `Beispieldaten ergeben 148,20 aus 187,70 gegen 39,50`() = runTest {
        Fixtures.insertMockup(persons, entries)

        val content = viewModel().content()

        assertThat(content.incoming).isEqualTo(Money.of(187, 70))
        assertThat(content.outgoing).isEqualTo(Money.of(39, 50))
        assertThat(content.total).isEqualTo(Money.of(148, 20))
        assertThat(content.today).isEqualTo(Fixtures.today)
    }

    @Test
    fun `nach Betrag steht der größte Betrag oben, egal in welche Richtung`() {
        val people = listOf(
            balance(1, "Anna Weber", -120_00),
            balance(2, "Lena Maurer", 96_40),
            balance(3, "Tom Kern", -39_50),
        )

        val content = OverviewViewModel.buildState(people, OverviewSort.AMOUNT, Fixtures.today)
            as OverviewState.Content

        assertThat(content.names()).containsExactly("Anna Weber", "Lena Maurer", "Tom Kern").inOrder()
        assertThat(content.total).isEqualTo(Money(-63_10))
    }

    @Test
    fun `nach Name und nach letzter Buchung sortiert`() = runTest {
        Fixtures.insertMockup(persons, entries)
        val viewModel = viewModel()
        assertThat(viewModel.content().names()).containsExactly("Lena Maurer", "Jonas Seidl", "Tom Kern").inOrder()

        viewModel.selectSort(OverviewSort.NAME)
        val byName = viewModel.state.filterIsInstance<OverviewState.Content>().first { it.sort == OverviewSort.NAME }
        assertThat(byName.names()).containsExactly("Jonas Seidl", "Lena Maurer", "Tom Kern").inOrder()

        viewModel.selectSort(OverviewSort.RECENT)
        val recent = viewModel.state.filterIsInstance<OverviewState.Content>().first { it.sort == OverviewSort.RECENT }
        // Lena 15.12., Jonas 1.12., Tom 28.11.
        assertThat(recent.names()).containsExactly("Lena Maurer", "Jonas Seidl", "Tom Kern").inOrder()
    }

    @Test
    fun `ohne Buchung steht eine Person bei letzter Buchung unten`() {
        val people = listOf(balance(1, "Anna Weber", 5_00, date = null), balance(2, "Tom Kern", 1_00))

        val content = OverviewViewModel.buildState(people, OverviewSort.RECENT, Fixtures.today)
            as OverviewState.Content

        assertThat(content.names()).containsExactly("Tom Kern", "Anna Weber").inOrder()
    }

    @Test
    fun `die Sortierung bleibt nach einem Neustart erhalten`() = runTest {
        Fixtures.insertMockup(persons, entries)
        val firstRun = Job()
        val first =
            OverviewViewModel(persons, loans, settingsIn(CoroutineScope(coroutineContext + firstRun)), Fixtures.clock)
        first.content()
        first.selectSort(OverviewSort.NAME)
        first.state.first { it is OverviewState.Content && it.sort == OverviewSort.NAME }
        firstRun.cancelAndJoin()

        val second = viewModel()

        assertThat(second.content().sort).isEqualTo(OverviewSort.NAME)
    }

    @Test
    fun `ausgeglichene Personen stehen getrennt unter Quitt`() {
        val people = listOf(balance(1, "Lena Maurer", 96_40), balance(2, "Anna Weber", 0))

        val content = OverviewViewModel.buildState(people, OverviewSort.AMOUNT, Fixtures.today)
            as OverviewState.Content

        assertThat(content.names()).containsExactly("Lena Maurer")
        assertThat(content.settled.map { it.person.name }).containsExactly("Anna Weber")
    }

    @Test
    fun `archivierte Personen stehen getrennt und zählen nicht mit`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val tom = persons.observe(people.tom).first()!!.person
        persons.update(tom.copy(archived = true))

        val content = viewModel().content()

        assertThat(content.names()).doesNotContain("Tom Kern")
        assertThat(content.settled.map { it.person.name }).doesNotContain("Tom Kern")
        assertThat(content.archived.map { it.person.name }).containsExactly("Tom Kern")
        assertThat(content.outgoing).isEqualTo(Money.ZERO)
        assertThat(content.total).isEqualTo(Money.of(187, 70))
    }

    @Test
    fun `sind alle archiviert, bleiben sie erreichbar`() = runTest {
        val tom = persons.observe(persons.create("Tom Kern")).first()!!.person
        persons.update(tom.copy(archived = true))

        val content = viewModel().content()

        assertThat(content.open).isEmpty()
        assertThat(content.archived.map { it.person.name }).containsExactly("Tom Kern")
    }

    @Test
    fun `Ausgeliehenes steht mit Namen da, was zuerst zurück sein soll, zuerst`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val today = Fixtures.today
        loans.add(NewLoan(people.lena, LoanDirection.LENT, "Bohrmaschine", "", null, today.minusDays(3), null))
        loans.add(NewLoan(people.tom, LoanDirection.BORROWED, "Roman", "", null, today, today.plusDays(9)))
        loans.add(NewLoan(people.jonas, LoanDirection.LENT, "Zelt", "", null, today.minusDays(20), today.minusDays(2)))
        val back = loans.add(NewLoan(people.lena, LoanDirection.LENT, "Beamer", "", null, today.minusDays(9), null))
        loans.markReturned(back, today)

        val content = viewModel().state.filterIsInstance<OverviewState.Content>().first { it.loans.size == 3 }

        assertThat(content.loans.map { it.loan.title to it.personName }).containsExactly(
            "Zelt" to "Jonas Seidl",
            "Roman" to "Tom Kern",
            "Bohrmaschine" to "Lena Maurer",
        ).inOrder()
    }

    private fun balance(id: Long, name: String, cents: Long, date: LocalDate? = Fixtures.today) = PersonBalance(
        person = GalleryPeople.person(id, name),
        balance = Money(cents),
        entryCount = 1,
        lastEntryTitle = "Pizza",
        lastEntryDate = date,
    )
}
