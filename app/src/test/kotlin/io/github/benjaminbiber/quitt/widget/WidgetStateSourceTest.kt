package io.github.benjaminbiber.quitt.widget

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.settings.DataStoreSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetStateSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var db: QuittDatabase
    private val persons by lazy { RoomPersonRepository(db, Fixtures.clock) }
    private val entries by lazy { RoomEntryRepository(db, Fixtures.clock) }

    @Before
    fun setUp() {
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() = db.close()

    private fun TestScope.settings() = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("s.preferences_pb") },
    )

    @Test
    fun `zeigt den Saldo und die größten offenen Posten`() = runTest {
        Fixtures.insertMockup(persons, entries)

        assertThat(WidgetStateSource(persons, settings()).states.first()).isEqualTo(WidgetSamples.mockup)
    }

    @Test
    fun `höchstens fünf Personen, Ausgeglichene fehlen, der Saldo zählt alle`() = runTest {
        Fixtures.insertMockup(persons, entries)
        val mia = persons.create("Mia Lang")
        persons.create("Ohne Buchung")
        entries.add(listOf(Fixtures.entry(mia, -50_00, "Kino", Category.LEISURE, Fixtures.today)))
        listOf("Nora Beck" to 5_00L, "Paul Ott" to 3_00L).forEach { (name, cents) ->
            entries.add(listOf(Fixtures.entry(persons.create(name), cents, "Kaffee", Category.FOOD, Fixtures.today)))
        }

        val state = WidgetStateSource(persons, settings()).states.first() as WidgetState.Content

        assertThat(state.people.map { it.name })
            .containsExactly("Lena Maurer", "Jonas Seidl", "Mia Lang", "Tom Kern", "Nora Beck").inOrder()
        assertThat(state.total).isEqualTo(Money(106_20))
    }

    @Test
    fun `eine neue Buchung und die App-Sperre ändern den Stand`() = runTest {
        val people = Fixtures.insertMockup(persons, entries)
        val settings = settings()

        WidgetStateSource(persons, settings).states.test {
            assertThat((awaitItem() as WidgetState.Content).total).isEqualTo(Money(148_20))

            entries.add(listOf(Fixtures.entry(people.tom, 10_00, "Eis", Category.FOOD, Fixtures.today)))
            assertThat((awaitItem() as WidgetState.Content).total).isEqualTo(Money(158_20))

            settings.update { it.copy(appLock = true) }
            assertThat(awaitItem()).isEqualTo(WidgetState.Locked)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
