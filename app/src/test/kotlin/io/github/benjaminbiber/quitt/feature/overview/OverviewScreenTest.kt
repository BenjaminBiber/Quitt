package io.github.benjaminbiber.quitt.feature.overview

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import io.github.benjaminbiber.quitt.feature.loan.LoanSamples
import io.github.benjaminbiber.quitt.ui.components.GalleryPeople
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class OverviewScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<PersonId>()
    private var added = 0
    private var lent = 0
    private val loans = mutableListOf<LoanId>()
    private var sort: OverviewSort? = null

    /** Lena, Jonas, Tom wie in der Bildvorlage, dazu Anna mit Saldo null. */
    private val mockup = OverviewViewModel.buildState(
        GalleryPeople.balances(Fixtures.today),
        OverviewSort.AMOUNT,
        Fixtures.today,
    )

    private fun show(state: OverviewState, dark: Boolean = true) {
        compose.setContent {
            QuittTheme(darkTheme = dark) {
                OverviewContent(
                    state = state,
                    onPerson = { opened += it },
                    onAdd = { added++ },
                    onSettings = {},
                    onSort = { sort = it },
                    onLend = { lent++ },
                    onLoan = { loans += it },
                )
            }
        }
    }

    /** Wie [mockup], dazu Bohrmaschine, Zelt (überfällig) und Roman. */
    private val withLoans = OverviewViewModel.buildState(
        GalleryPeople.balances(Fixtures.today),
        OverviewSort.AMOUNT,
        Fixtures.today,
        LoanSamples.open,
    )

    private fun capture(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")

    @Test
    fun `Bild dunkel`() {
        show(mockup)
        capture("overview_dark")
    }

    @Test
    fun `Bild hell`() {
        show(mockup, dark = false)
        capture("overview_light")
    }

    @Test
    fun `Bild leer`() {
        show(OverviewState.Empty)
        compose.onNodeWithText("Noch nichts angeschrieben. Wer hat zuletzt für wen bezahlt?").assertIsDisplayed()
        capture("overview_empty")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-420dpi", fontScale = 2f)
    fun `Bild mit Schriftgröße 200 Prozent`() {
        show(mockup)
        capture("overview_font200")
    }

    @Test
    fun `zeigt Überschrift und Summen der Bildvorlage`() {
        show(mockup)
        compose.onNodeWithText("Unterm Strich bekommst du").assertIsDisplayed()
        compose.onNodeWithText("187,70", substring = true).assertExists()
        compose.onAllNodesWithText("39,50", substring = true).assertCountEquals(2)
    }

    @Test
    fun `Antippen öffnet die Person, Anschreiben den Editor`() {
        show(mockup)
        compose.onNodeWithText("Lena Maurer").performClick()
        compose.onNodeWithText("Anschreiben", useUnmergedTree = true).performClick()
        compose.runOnIdle {
            assertThat(opened).containsExactly(PersonId(1))
            assertThat(added).isEqualTo(1)
        }
    }

    @Test
    fun `Bild mit Ausgeliehenem dunkel`() {
        show(withLoans)
        capture("overview_loans_dark")
    }

    @Test
    fun `Bild mit Ausgeliehenem hell`() {
        show(withLoans, dark = false)
        capture("overview_loans_light")
    }

    @Test
    fun `Ausgeliehenes nennt die Person, Antippen öffnet es, Verleihen den Editor`() {
        show(withLoans)
        compose.onNodeWithText("bei Jonas Seidl seit 3 Wochen, 3 Tage überfällig").assertExists()
        compose.onNodeWithText("von Tom Kern seit 10 Tagen, bis 3. Jan. 2027").assertExists()
        compose.onNodeWithText("Zelt").performClick()
        compose.onNodeWithText("Verleihen", useUnmergedTree = true).performClick()
        compose.runOnIdle {
            assertThat(loans).containsExactly(LoanId(2))
            assertThat(lent).isEqualTo(1)
        }
    }

    @Test
    fun `Ausgeglichene sind unter Quitt eingeklappt`() {
        show(mockup)
        compose.onNodeWithText("Anna Weber").assertDoesNotExist()
        compose.onNodeWithText("Quitt (1)").performClick()
        compose.onNodeWithText("Anna Weber").assertExists()
    }

    /** Tom mit offenem Betrag im Archiv. */
    private val withArchive = OverviewViewModel.buildState(
        GalleryPeople.balances(Fixtures.today).map {
            if (it.person.name == "Tom Kern") it.copy(person = it.person.copy(archived = true)) else it
        },
        OverviewSort.AMOUNT,
        Fixtures.today,
    )

    @Test
    fun `Archivierte sind eingeklappt erreichbar und der Hinweis nennt die fehlenden Beträge`() {
        show(withArchive)
        compose.onNodeWithText("Tom Kern").assertDoesNotExist()
        compose.onNodeWithText("Archiviert (1)").performClick()
        compose.onNodeWithText("Was hier offen ist, zählt oben nicht mit.").assertExists()
        compose.onNodeWithText("Tom Kern").performClick()
        compose.runOnIdle { assertThat(opened).containsExactly(PersonId(3)) }
    }

    @Test
    fun `Bild mit Archiv dunkel`() {
        show(withArchive)
        compose.onNodeWithText("Archiviert (1)").performClick()
        capture("overview_archived_dark")
    }

    @Test
    fun `Bild mit Archiv hell`() {
        show(withArchive, dark = false)
        compose.onNodeWithText("Archiviert (1)").performClick()
        capture("overview_archived_light")
    }

    @Test
    fun `Sortierung über das Wort neben Offen`() {
        show(mockup)
        compose.onNodeWithText("Nach Betrag").performClick()
        compose.onNodeWithText("Nach Name").performClick()
        compose.runOnIdle { assertThat(sort).isEqualTo(OverviewSort.NAME) }
    }
}
