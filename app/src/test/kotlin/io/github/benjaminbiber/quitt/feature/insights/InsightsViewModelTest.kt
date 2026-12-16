package io.github.benjaminbiber.quitt.feature.insights

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.insights.InsightsPeriod
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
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
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class InsightsViewModelTest {
    private lateinit var database: QuittDatabase
    private val persons get() = RoomPersonRepository(database, Fixtures.clock)
    private val entries get() = RoomEntryRepository(database, Fixtures.clock)
    private val november = YearMonth.of(2026, 11)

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

    private fun viewModel() = InsightsViewModel(persons, entries, Fixtures.clock)

    private suspend fun InsightsViewModel.content(predicate: (InsightsState.Content) -> Boolean = { true }) =
        state.filterIsInstance<InsightsState.Content>().first(predicate)

    @Test
    fun `ohne Buchung ist die Auswertung leer, auch wenn es Personen gibt`() = runTest {
        persons.create("Lena Maurer")

        assertThat(viewModel().state.first { it != InsightsState.Loading }).isEqualTo(InsightsState.Empty)
    }

    @Test
    fun `Beispieldaten ergeben 207,70 ausgelegt und 20 zurück`() = runTest {
        Fixtures.insertMockup(persons, entries)

        val content = viewModel().content()

        assertThat(content.period).isEqualTo(InsightsPeriod.SIX_MONTHS)
        assertThat(content.insights.months).hasSize(6)
        assertThat(content.insights.spent).isEqualTo(Money.of(207, 70))
        assertThat(content.insights.repaid).isEqualTo(Money.of(20))
        assertThat(content.open.map { it.person.name })
            .containsExactly("Lena Maurer", "Jonas Seidl", "Tom Kern").inOrder()
    }

    @Test
    fun `Monat antippen filtert, noch einmal hebt es auf`() = runTest {
        Fixtures.insertMockup(persons, entries)
        val viewModel = viewModel()

        viewModel.toggleMonth(november)
        val filtered = viewModel.content { it.selectedMonth == november }
        assertThat(filtered.insights.spent).isEqualTo(Money.of(128, 81))
        assertThat(filtered.insights.categories.map { it.category })
            .containsExactly(Category.FOOD, Category.LEISURE).inOrder()

        viewModel.toggleMonth(november)
        assertThat(viewModel.content { it.selectedMonth == null }.insights.spent).isEqualTo(Money.of(207, 70))
    }

    @Test
    fun `anderer Zeitraum lädt ältere Buchungen und vergisst den Monat`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        entries.add(listOf(Fixtures.entry(people.tom, 30_00, "Sprit", Category.TRAVEL, LocalDate.of(2026, 1, 1))))
        val viewModel = viewModel()
        viewModel.toggleMonth(november)
        viewModel.content { it.selectedMonth == november }

        viewModel.selectPeriod(InsightsPeriod.THIS_YEAR)
        val year = viewModel.content { it.period == InsightsPeriod.THIS_YEAR }

        assertThat(year.selectedMonth).isNull()
        assertThat(year.insights.months).hasSize(12)
        assertThat(year.insights.months.first().spent).isEqualTo(Money.of(30))
        assertThat(year.insights.spent).isEqualTo(Money.of(237, 70))
    }

    @Test
    fun `nur ältere Buchungen zeigen Monate mit 0 Euro statt der leeren Seite`() = runTest {
        val lena = persons.create("Lena Maurer")
        entries.add(listOf(Fixtures.entry(lena, 30_00, "Sprit", Category.TRAVEL, LocalDate.of(2025, 1, 1))))

        val content = viewModel().content()

        assertThat(content.insights.months.map { it.spent }.distinct()).containsExactly(Money.ZERO)
        assertThat(content.open).hasSize(1)
    }
}
