package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.await
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPurchaseRepository
import io.github.benjaminbiber.quitt.data.repo.RoomStandingOrderRepository
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.navigation.Route
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Die Seite mit echtem ViewModel und Datenbank, bedient wie mit dem Finger. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class EntryEditorScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val navigator = FakeNavigator()
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private lateinit var entries: EntryRepository
    private lateinit var people: Fixtures.People
    private lateinit var viewModel: EntryEditorViewModel

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        entries = RoomEntryRepository(db, Fixtures.clock)
        people = runBlocking { Fixtures.insertMockup(RoomPersonRepository(db, Fixtures.clock), entries) }
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
    }

    private fun create(person: PersonId? = null, entry: EntryId? = null) {
        val persons = RoomPersonRepository(db, Fixtures.clock)
        val orders = RoomStandingOrderRepository(db, Fixtures.clock)
        viewModel = EntryEditorViewModel(
            persons = persons,
            entries = entries,
            purchases = RoomPurchaseRepository(db, Fixtures.clock),
            orders = orders,
            processor = StandingOrderProcessor(orders, persons, Fixtures.clock),
            clock = Fixtures.clock,
            savedState = SavedStateHandle(),
            personId = person,
            entryId = entry,
            categoryName = { it.name },
        )
        viewModels.keep(viewModel)
    }

    private fun start(person: PersonId? = null, entry: EntryId? = null, numberPad: NumberPad = NumberPad.QUITT) {
        create(person, entry)
        compose.setContent {
            CompositionLocalProvider(LocalNumberPad provides numberPad) {
                QuittTheme(darkTheme = true) { EntryEditorPage(viewModel, navigator) }
            }
        }
        await { viewModel.state.people.isNotEmpty() && viewModel.state.status == EditorStatus.READY }
    }

    private fun await(condition: () -> Boolean) = compose.await(condition = condition)

    private fun entriesOf(id: PersonId): List<Entry> = runBlocking { entries.observeForPerson(id).first() }

    private fun button(text: String): SemanticsMatcher = hasText(text) and hasClickAction()

    private fun type(keys: String) = keys.forEach { key ->
        if (key == ',') {
            compose.onNodeWithContentDescription("Komma").performClick()
        } else {
            compose.onNode(button(key.toString())).performClick()
        }
    }

    private fun save(label: String = "Anschreiben") {
        compose.onNode(button(label)).performClick()
        await { navigator.backs > 0 }
    }

    @Test
    fun `in drei Handgriffen fertig`() {
        start()
        compose.onNodeWithText("Wer war dabei?").assertIsDisplayed()
        compose.onNode(button("Anschreiben")).assertIsNotEnabled()

        compose.onNodeWithText("Tom").performClick()
        type("12,5")
        compose.onNodeWithText("nur Tom").assertIsDisplayed()
        save()

        assertThat(entriesOf(people.tom).first().amount).isEqualTo(Money(12_50))
        assertThat(navigator.backs).isEqualTo(1)
    }

    @Test
    fun `Wiederholen legt einen Dauerauftrag an statt einer zweiten Buchung`() {
        start()
        val before = entriesOf(people.tom).size
        compose.onNodeWithText("Tom").performClick()
        type("8")

        compose.onNode(button("Wiederholen")).performScrollTo().performClick()
        await { compose.onAllNodes(button("Nicht wiederholen")).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(button("Wiederholen"))[1].performClick()
        await { compose.onAllNodesWithText("Jeden Monat am 16.").fetchSemanticsNodes().isNotEmpty() }
        save()

        val tom = entriesOf(people.tom)
        assertThat(tom).hasSize(before + 1)
        assertThat(tom.first().standingOrderId).isNotNull()
        assertThat(tom.first().date).isEqualTo(Fixtures.today)
    }

    @Test
    fun `beim Ändern einer Buchung gibt es kein Wiederholen`() {
        start(entry = entriesOf(people.tom).single().id)

        compose.onNodeWithText("Wiederholen").assertDoesNotExist()
    }

    @Test
    fun `Auswahl aus dem Picker teilt durch drei und blendet den Zahler aus`() {
        start()
        compose.onNodeWithText("Person").performClick()
        assertThat(navigator.opened).containsExactly(Route.PersonPicker(multiple = true))
        navigator.pickedPersons.value = listOf(people.lena, people.jonas)
        type("62,40")

        compose.onNodeWithText("geteilt durch 3, je 20,80 €").assertIsDisplayed()
        compose.onNodeWithText("Ich hab bezahlt").assertDoesNotExist()
        assertThat(navigator.pickedPersons.value).isNull()
    }

    @Test
    fun `Betrag pro Person bucht jedem den vollen Betrag`() {
        start()
        compose.onNodeWithText("Pro Person").assertDoesNotExist()
        compose.onNodeWithText("Person").performClick()
        navigator.pickedPersons.value = listOf(people.lena, people.jonas)
        compose.onNodeWithText("Pro Person").performClick()
        compose.onNodeWithText("für jede der 2 Personen").assertIsDisplayed()
        type("16,5")
        compose.onNodeWithText("je Person, zusammen 33,00\u00A0€").assertIsDisplayed()
        save()

        assertThat(entriesOf(people.lena).first().amount).isEqualTo(Money(16_50))
        assertThat(entriesOf(people.jonas).first().amount).isEqualTo(Money(16_50))
    }

    @Test
    fun `mit der Tastatur von Android fehlt der Ziffernblock und der getippte Betrag zählt`() {
        start(person = people.lena, numberPad = NumberPad.ANDROID)
        compose.onNodeWithContentDescription("Komma").assertDoesNotExist()

        compose.onNodeWithContentDescription("Betrag eintippen").performTextInput("16.5")
        compose.onNodeWithText("16,5\u00A0€").assertIsDisplayed()
        save()

        assertThat(entriesOf(people.lena).first().amount).isEqualTo(Money(16_50))
    }

    @Test
    fun `Lena hat bezahlt und teilt mit mir`() {
        start(person = people.lena)
        compose.onNodeWithText("Lena hat bezahlt").performClick()
        compose.onNodeWithText("Person").assertDoesNotExist()
        type("30")
        compose.onNodeWithText("nur für dich").performClick()
        compose.onNodeWithText("Lena mitrechnen").performClick()
        compose.onNodeWithText("Fertig").performClick()
        compose.onNodeWithText("geteilt durch 2, je 15,00 €").assertIsDisplayed()
        save()

        assertThat(entriesOf(people.lena).first().amount).isEqualTo(Money(-15_00))
    }

    @Test
    fun `feste Beträge mit falscher Summe sperren und nennen die Differenz`() {
        start()
        navigator.pickedPersons.value = listOf(people.lena, people.jonas)
        type("62,40")
        compose.onNodeWithText("geteilt durch 3", substring = true).performClick()
        compose.onNodeWithText("Feste Beträge").performClick()
        compose.onNodeWithContentDescription("Betrag für Lena").performTextInput("50")
        compose.onNodeWithContentDescription("Betrag für Jonas").performTextInput("9,20")
        compose.onNodeWithText("Fertig").performScrollTo().performClick()

        compose.onNodeWithText("Noch 3,20 € zu verteilen").assertIsDisplayed()
        compose.onNode(button("Anschreiben")).assertIsNotEnabled()
        compose.runOnIdle { viewModel.change { withExact(Party.Me, "3,20") } }
        compose.onNode(button("Anschreiben")).assertIsEnabled()
    }

    @Test
    fun `beim Tippen des Titels weicht der Ziffernblock`() {
        start(person = people.lena)
        compose.onNodeWithText("Titel").performClick()
        compose.onNode(button("7")).assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextInput("Pizza")
        compose.onNodeWithContentDescription("0 Euro").performClick()

        compose.onNode(button("7")).assertIsDisplayed()
        compose.onNodeWithText("Pizza").assertIsDisplayed()
    }

    @Test
    fun `Ändern zeigt den Hinweis und behält ID und Gruppe`() {
        val before = entriesOf(people.lena).single { it.title == "Hüttenwochenende" }
        start(entry = before.id)
        compose.onNodeWithText("Teil einer geteilten Ausgabe").assertIsDisplayed()
        compose.onNodeWithText("Ich hab bezahlt").assertDoesNotExist()

        compose.onNodeWithContentDescription("Löschen").performClick()
        type("5")
        save("Speichern")

        assertThat(entriesOf(people.lena).single { it.id == before.id }).isEqualTo(before.copy(amount = Money(62_45)))
    }

    @Test
    fun `Zurück fragt nur bei ungespeicherten Eingaben`() {
        start()
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.runOnIdle { assertThat(navigator.backs).isEqualTo(1) }

        type("5")
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithText("Eingabe verwerfen?").assertIsDisplayed()
        compose.onNodeWithText("Weiter bearbeiten").performClick()
        compose.runOnIdle { assertThat(navigator.backs).isEqualTo(1) }

        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithText("Verwerfen").performClick()
        compose.runOnIdle { assertThat(navigator.backs).isEqualTo(2) }
    }

    @Test
    fun `Eingaben und offenes Textfeld überleben das Drehen`() {
        create(person = people.lena)
        val restoration = StateRestorationTester(compose)
        restoration.setContent { QuittTheme(darkTheme = true) { EntryEditorPage(viewModel, navigator) } }
        type("12,5")
        compose.onNodeWithText("Titel").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Kino")

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("12,5 €").assertIsDisplayed()
        compose.onNode(hasSetTextAction() and hasText("Kino")).assertIsDisplayed()
    }
}
