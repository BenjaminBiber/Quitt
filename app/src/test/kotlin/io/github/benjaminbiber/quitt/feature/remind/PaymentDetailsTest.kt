package io.github.benjaminbiber.quitt.feature.remind

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.settings.PaymentDetails
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class PaymentDetailsTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var viewModel: PaymentDetailsViewModel

    private fun show(settings: RemindSamples.FakeSettings) {
        viewModel = PaymentDetailsViewModel(settings)
        compose.setContent {
            QuittTheme { PaymentDetailsContent(viewModel.form, viewModel::edit, viewModel::save, onBack = {}) }
        }
        compose.waitForIdle()
    }

    private fun save() {
        compose.onNodeWithText("Speichern").performClick()
        compose.waitForIdle()
    }

    @Test
    fun `speichert IBAN ohne Leerzeichen und kürzt die PayPal-Adresse`() {
        val settings = RemindSamples.FakeSettings()
        show(settings)
        compose.onNodeWithText("Kontoinhaber").performTextReplacement(" Max Muster ")
        compose.onNodeWithText("IBAN").performTextReplacement("de89 3704 0044 0532 0130 00")
        compose.onNodeWithText("PayPal.me-Name").performTextReplacement("https://paypal.me/maxmuster")
        save()

        assertThat(settings.settings.value.payment).isEqualTo(RemindSamples.payment)
        assertThat(viewModel.saved).isTrue()
    }

    @Test
    fun `falsche Prüfziffer und fehlender Name werden erklärt statt gespeichert`() {
        val settings = RemindSamples.FakeSettings()
        show(settings)
        compose.onNodeWithText("IBAN").performTextReplacement("DE88 3704 0044 0532 0130 00")
        compose.onAllNodesWithText("Diese IBAN stimmt nicht", substring = true).assertCountEquals(0)
        save()

        compose.onNodeWithText("Diese IBAN stimmt nicht", substring = true).assertExists()
        compose.onNodeWithText("Trag den Namen ein", substring = true).assertExists()
        assertThat(settings.settings.value.payment).isEqualTo(PaymentDetails.EMPTY)
        assertThat(viewModel.saved).isFalse()
    }

    private fun copy(text: String) {
        val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(
            ClipboardManager::class.java,
        )
        clipboard.setPrimaryClip(ClipData.newPlainText("", text))
    }

    private fun paste() {
        compose.onNodeWithContentDescription("Kopierte IBAN einfügen").performClick()
        compose.waitForIdle()
    }

    @Test
    fun `holt die IBAN aus kopiertem Text`() {
        show(RemindSamples.FakeSettings())
        copy("Max Muster\nIBAN: DE89370400440532013000\nBIC: COBADEFFXXX")
        paste()

        compose.onNodeWithText("DE89 3704 0044 0532 0130 00").assertExists()
    }

    @Test
    fun `ohne kopierte IBAN bleibt das Feld stehen und erklärt, was fehlt`() {
        show(RemindSamples.FakeSettings(RemindSamples.payment))
        copy("Bis morgen!")
        paste()

        compose.onNodeWithText("Du hast keine IBAN kopiert", substring = true).assertExists()
        compose.onNodeWithText("DE89 3704 0044 0532 0130 00").performTextReplacement("DE89")
        compose.onAllNodesWithText("Du hast keine IBAN kopiert", substring = true).assertCountEquals(0)
    }

    @Test
    fun `der Kontoinhaber ist fürs automatische Ausfüllen als Name erkennbar`() {
        show(RemindSamples.FakeSettings())

        compose.onNodeWithText("Kontoinhaber")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentType, ContentType.PersonFullName))
    }

    @Test
    fun `mehrere Felder auf einmal ausfüllen überschreibt keins`() {
        show(RemindSamples.FakeSettings())
        compose.runOnIdle {
            viewModel.edit { it.copy(holder = "Max Muster") }
            viewModel.edit { it.withIban("DE89370400440532013000") }
        }

        compose.onNodeWithText("Max Muster").assertExists()
        compose.onNodeWithText("DE89370400440532013000").assertExists()
    }

    @Test
    fun `zeigt Gespeichertes in Vierergruppen und lässt sich leeren`() {
        val settings = RemindSamples.FakeSettings(RemindSamples.payment)
        show(settings)
        compose.onNodeWithText("DE89 3704 0044 0532 0130 00").performTextReplacement("")
        compose.onNodeWithText("Max Muster").performTextReplacement("")
        compose.onNodeWithText("maxmuster").performTextReplacement("")
        save()

        assertThat(settings.settings.value.payment).isEqualTo(PaymentDetails.EMPTY)
    }
}
