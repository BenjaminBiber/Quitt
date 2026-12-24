package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class PurchaseDetailContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<Any>()

    private fun show(purchase: Purchase) = compose.setContent {
        QuittTheme(darkTheme = true) {
            PurchaseDetailContent(
                PurchaseSamples.detail(purchase),
                PurchaseDetailActions(
                    onEdit = { calls += "edit" },
                    onAddItem = { calls += "add" },
                    onOpenItem = { calls += it },
                    onDistribute = { calls += "distribute" },
                ),
            )
        }
    }

    @Test
    fun `Positionen antippen, hinzufügen, gemeinsam aufteilen`() {
        show(PurchaseSamples.collecting)

        compose.onNodeWithText("3 Positionen").assertIsDisplayed()
        compose.onNodeWithText("Käse").performClick()
        compose.onNodeWithText("Position").performClick()
        compose.onNodeWithText("Aufteilen").performClick()

        assertThat(calls).containsExactly(PurchaseItemId(1), "add", "distribute").inOrder()
    }

    @Test
    fun `der eigene Betrag steht als Zeile bei den Positionen`() {
        show(PurchaseSamples.printer.copy(title = "Laser", items = PurchaseSamples.collecting.items.take(1)))

        compose.onNodeWithText("2 Positionen").assertIsDisplayed()
        compose.onNode(hasText("Laser") and hasClickAction()).performClick()

        assertThat(calls).containsExactly("edit")
    }

    @Test
    fun `ohne Betrag fehlt „Aufteilen“`() {
        show(PurchaseSamples.empty)

        compose.onNodeWithText("Aufteilen").assertDoesNotExist()
    }

    @Test
    fun `aufgeteilt zeigt sie, wer wie viel zahlt, und die Positionen stehen fest`() {
        show(PurchaseSamples.collecting.copy(shares = PurchaseSamples.raclette.shares))

        compose.onNodeWithText("Lena Maurer").assertIsDisplayed()
        compose.onNodeWithText("Aufteilen").assertDoesNotExist()
        compose.onNode(hasText("Käse") and hasClickAction()).assertDoesNotExist()
    }
}
