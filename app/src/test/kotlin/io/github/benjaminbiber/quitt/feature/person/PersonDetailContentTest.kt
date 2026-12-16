package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class PersonDetailContentTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(
        state: PersonDetailState,
        actions: PersonDetailActions = PersonDetailActions(),
        deleted: Entry? = null,
    ) {
        compose.setContent { QuittTheme { PersonDetailContent(state, deleted, actions) } }
    }

    @Test
    fun `bei positivem Saldo Quitt machen und Erinnern`() {
        show(PersonSamples.state())
        compose.onNodeWithText("Quitt machen").assertExists()
        compose.onNodeWithText("Erinnern").assertExists()
        compose.onNodeWithText("bekommst du von Lena").assertExists()
    }

    @Test
    fun `bei negativem Saldo nur Quitt machen`() {
        show(PersonSamples.state(balanceCents = -39_50, name = "Tom Kern"))
        compose.onNodeWithText("Quitt machen").assertExists()
        compose.onAllNodesWithText("Erinnern").assertCountEquals(0)
        compose.onNodeWithText("schuldest du Tom").assertExists()
    }

    @Test
    fun `bei Saldo null keine Knöpfe`() {
        show(PersonSamples.state(balanceCents = 0))
        compose.onAllNodesWithText("Quitt machen").assertCountEquals(0)
        compose.onAllNodesWithText("Erinnern").assertCountEquals(0)
        compose.onNodeWithText("Ihr seid quitt").assertExists()
    }

    @Test
    fun `Verlauf mit Monaten, Zusatz und Dauerauftrag`() {
        show(PersonSamples.state())
        compose.onNodeWithText("Dezember").assertExists()
        compose.onNodeWithText("November").assertExists()
        compose.onNodeWithText("Sa., 12. Dez., geteilt durch 4").assertExists()
        compose.onNodeWithText("Di., 15. Dez., Dauerauftrag").assertExists()
        compose.onNodeWithText("Jeden Monat am 15., nächstes Mal in 30 Tagen").assertExists()
    }

    @Test
    fun `Wischen nach links löscht die Buchung`() {
        val deleted = mutableListOf<EntryId>()
        show(PersonSamples.state(), PersonDetailActions(deleteEntry = { deleted += it }))
        compose.onNodeWithText("Festivalticket").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertThat(deleted).containsExactly(EntryId(1))
    }

    @Test
    fun `TalkBack-Aktion löscht die Buchung`() {
        val deleted = mutableListOf<EntryId>()
        show(PersonSamples.state(), PersonDetailActions(deleteEntry = { deleted += it }))
        // Derselbe Knoten trägt Text und Aktion, sonst liest TalkBack die Aktion ohne ihre Buchung vor.
        val row = compose.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions) and hasText("Hüttenwochenende"),
        )
        val action = row.fetchSemanticsNode().config[SemanticsActions.CustomActions].single()
        assertThat(action.label).isEqualTo("Löschen")
        compose.runOnIdle { action.action() }
        assertThat(deleted).containsExactly(EntryId(3))
    }

    @Test
    fun `Snackbar bietet Rückgängig an`() {
        var undone = false
        val entry = PersonSamples.entries.first { it.title == "Hüttenwochenende" }
        var deleted by mutableStateOf<Entry?>(null)
        compose.setContent {
            QuittTheme {
                PersonDetailContent(
                    PersonSamples.state(),
                    deleted,
                    PersonDetailActions(undoDelete = {
                        undone =
                            true
                    }),
                )
            }
        }
        deleted = entry
        compose.onNodeWithText("Hüttenwochenende gelöscht").assertExists()
        compose.onNodeWithText("Rückgängig").performClick()
        compose.waitForIdle()
        assertThat(undone).isTrue()
    }

    @Test
    fun `Löschdialog nennt die Zahl der Buchungen`() {
        var confirmed = false
        show(PersonSamples.state(), PersonDetailActions(deletePerson = { confirmed = true }))
        compose.onNodeWithContentDescription("Weitere Aktionen").performClick()
        compose.onNodeWithText("Löschen").performClick()
        compose
            .onNodeWithText("Lena und 4 Buchungen werden gelöscht. Das lässt sich nicht rückgängig machen.")
            .assertExists()
        compose.onNodeWithText("Löschen").performClick()
        assertThat(confirmed).isTrue()
    }

    @Test
    fun `Rückzahlung lässt sich nicht öffnen, Ausgabe schon`() {
        val opened = mutableListOf<String>()
        show(PersonSamples.state(), PersonDetailActions(openEntry = { opened += it.title }))
        compose.onNodeWithText("Rückzahlung").performClick()
        compose.onNodeWithText("Festivalticket").performClick()
        assertThat(opened).containsExactly("Festivalticket")
    }
}
