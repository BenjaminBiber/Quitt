package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AmountKeyboardTest {
    @get:Rule
    val compose = createComposeRule()

    private var amount by mutableStateOf(AmountInput())
    private val field get() = compose.onNodeWithContentDescription("Betrag eintippen")

    private fun show(initial: String = "") {
        amount = AmountInput(initial)
        compose.setContent { QuittTheme { AmountKeyboard(amount, onAmount = { amount = it }) } }
    }

    private fun shown(): String = compose.runOnIdle { amount.display }

    @Test
    fun `holt sich den Fokus und tippt am Ende weiter`() {
        show("16")

        field.assertIsFocused()
        field.performTextInput(",")
        field.performTextInput("5")

        assertThat(shown()).isEqualTo("16,5")
    }

    @Test
    fun `Punkt wird zum Komma, überzählige Stellen und Buchstaben fallen weg`() {
        show()

        field.performTextInput("16.509 Euro")
        assertThat(shown()).isEqualTo("16,50")
        field.performTextInput("7")
        assertThat(shown()).isEqualTo("16,50")
        field.performTextReplacement("1234567")
        assertThat(shown()).isEqualTo("123456")
    }

    @Test
    fun `Löschen bis zum leeren Feld ergibt null`() {
        show("7")

        field.performTextReplacement("")

        assertThat(shown()).isEqualTo("0")
    }
}
