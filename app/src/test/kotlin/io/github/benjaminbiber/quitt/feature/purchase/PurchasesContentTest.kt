package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class PurchasesContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<PurchaseId>()
    private val distributed = mutableListOf<PurchaseId>()

    private fun show(state: PurchasesState) = compose.setContent {
        QuittTheme(darkTheme = true) {
            PurchasesContent(state, onAdd = {}, onOpen = { opened += it }, onDistribute = { distributed += it })
        }
    }

    @Test
    fun `nur Offenes zählt in die Summe`() {
        assertThat(PurchaseSamples.list.openTotal).isEqualTo(Money(163_90))
        assertThat(PurchaseSamples.list.open.map { it.id.value }).containsExactly(1L, 2L).inOrder()
        assertThat(PurchasesViewModel.buildState(emptyList(), PurchaseSamples.list.today))
            .isEqualTo(PurchasesState.Empty)
    }

    @Test
    fun `Antippen öffnet, „Aufteilen“ teilt auf`() {
        show(PurchaseSamples.list)

        compose.onNodeWithText("Drucker").assertTextContains("${Money(129_00).format()}, gestern").performClick()
        compose.onNodeWithContentDescription("Drucker aufteilen").performClick()

        assertThat(opened).containsExactly(PurchaseId(1))
        assertThat(distributed).containsExactly(PurchaseId(1))
    }

    @Test
    fun `Aufgeteiltes ist eingeklappt und nennt die Personen`() {
        show(PurchaseSamples.list)
        compose.onNodeWithText("Raclette-Abend").assertDoesNotExist()

        compose.onNodeWithText("Aufgeteilt (2)").performClick()

        compose.onNodeWithText("${Money(62_40).format()}, mit Lena und Jonas").assertIsDisplayed()
        compose.onNodeWithContentDescription("Raclette-Abend aufteilen").assertDoesNotExist()
    }

    @Test
    fun `gesammelte Positionen zählen zusammen, ohne Betrag gibt es nichts aufzuteilen`() {
        val purchases = listOf(PurchaseSamples.collecting, PurchaseSamples.empty)
        val state = PurchasesViewModel.buildState(purchases, PurchaseSamples.list.today) as PurchasesState.Content
        assertThat(state.openTotal).isEqualTo(Money(62_40))

        show(state)

        compose.onNodeWithText("${Money(62_40).format()}, 3 Positionen").assertIsDisplayed()
        compose.onNodeWithText("noch keine Positionen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Sommerfest aufteilen").assertDoesNotExist()
    }
}
