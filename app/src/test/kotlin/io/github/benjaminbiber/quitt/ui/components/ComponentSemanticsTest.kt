package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Was TalkBack vorliest und wie sich die Bausteine bedienen lassen. */
@RunWith(AndroidJUnit4::class)
class ComponentSemanticsTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        QuittTheme(darkTheme = true, content = content)
    }

    @Test
    fun `Waage nennt beide Seiten in einem Satz`() {
        show { BalanceScale(Money.of(187, 70), Money.of(39, 50)) }

        compose.onNodeWithContentDescription("Du bekommst 187,70 €, du schuldest 39,50 €").assertIsDisplayed()
    }

    @Test
    fun `Waage bei null nennt null`() {
        show { BalanceScale(Money.ZERO, Money.ZERO) }

        compose.onNodeWithContentDescription("Du bekommst 0,00 €, du schuldest 0,00 €").assertIsDisplayed()
    }

    @Test
    fun `Beträge mit Vorzeichen werden mit plus und minus gelesen`() {
        show {
            Column {
                AmountText(Money.of(12, 50), signed = true)
                AmountText(Money.of(-20), signed = true)
                AmountText(Money.of(-39, 5))
            }
        }

        compose.onNodeWithText("+ 12,50 €").assertIsDisplayed()
        compose.onNodeWithContentDescription("plus 12 Euro 50").assertIsDisplayed()
        compose.onNodeWithText("− 20,00 €").assertIsDisplayed()
        compose.onNodeWithContentDescription("minus 20 Euro").assertIsDisplayed()
        // Ohne Vorzeichen steht die Richtung im Wort daneben.
        compose.onNodeWithText("39,05 €").assertIsDisplayed()
        compose.onNodeWithContentDescription("39 Euro 5").assertIsDisplayed()
    }

    @Test
    fun `rollender Betrag ist ein Knoten mit dem ganzen Betrag`() {
        show { RollingAmount(Money.of(148, 20)) }

        compose.onNodeWithContentDescription("148 Euro 20").assertIsDisplayed()
    }

    @Test
    fun `Tastatur sendet Ziffern, Komma, Löschen und bei langem Druck alles löschen`() {
        val keys = mutableListOf<AmountKey>()
        show { AmountKeypad(onKey = { keys += it }) }

        compose.onNodeWithText("7").performClick()
        compose.onNodeWithContentDescription("Komma").performClick()
        compose.onNodeWithContentDescription("Löschen").performClick()
        compose.onNodeWithContentDescription("Löschen").performTouchInput { longClick() }

        assertThat(
            keys,
        ).containsExactly(AmountKey.Digit(7), AmountKey.Comma, AmountKey.Delete, AmountKey.Clear).inOrder()
        compose.onNodeWithText("0").assertHeightIsAtLeast(54.dp)
    }

    @Test
    fun `Zeile zeigt letzte Buchung relativ und die Richtung als Wort`() {
        val today = LocalDate.of(2026, 12, 16)
        show {
            Column { GalleryPeople.balances(today).forEach { PersonBalanceRow(it, today, onClick = {}) } }
        }

        compose.onNodeWithText("Handyvertrag, gestern").assertIsDisplayed()
        compose.onNodeWithText("Netflix, am 1. Dezember").assertIsDisplayed()
        compose.onNodeWithText("Pizza, am Samstag").assertIsDisplayed()
        compose.onNodeWithText("schuldest du").assertIsDisplayed()
        compose.onNodeWithText("quitt").assertIsDisplayed()
    }

    @Test
    fun `Chip ist mindestens 48 dp hoch antippbar`() {
        show { QuittChip("Essen", selected = true, onClick = {}) }

        compose.onNodeWithText("Essen", useUnmergedTree = false)
            .assertIsSelected()
            .assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `Umschalter meldet die Auswahl`() {
        var selected = 0
        show {
            SegmentedChoice(listOf("Ich hab bezahlt", "Lena hat bezahlt"), selected = 0, onSelect = { selected = it })
        }

        compose.onNodeWithText("Ich hab bezahlt").assertIsSelected()
        compose.onNodeWithText("Lena hat bezahlt").performClick()
        assertThat(selected).isEqualTo(1)
    }

    @Test
    fun `Kalenderblatt wird als Datum gelesen`() {
        show { DateTile(LocalDate.of(2026, 12, 16)) }

        compose.onNodeWithContentDescription("16. Dezember").assertIsDisplayed()
    }
}
