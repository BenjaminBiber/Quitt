package io.github.benjaminbiber.quitt.feature.remind

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.reminder.ReminderTone
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** „Erinnern“ und „Zahlungsdaten“ als Bild unter `src/test/screenshots/remind_<zustand>_<theme>.png`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class RemindScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            QuittTheme(darkTheme = theme == "dark", content = content)
        }
    }

    private fun capture(name: String) =
        compose.onRoot().captureRoboImage("src/test/screenshots/remind_${name}_$theme.png")

    @Composable
    private fun Remind(state: RemindState.Loaded) = RemindContent(
        state = state,
        tone = ReminderTone.CASUAL,
        editedText = null,
        attachGiroCode = true,
        giroCode = rememberGiroCode(state.giroCode),
        actions = RemindActions(),
    )

    @Test
    fun mitGiroCode() {
        show { Remind(RemindSamples.withPayment) }
        capture("girocode")
        // Auch im dunklen Design vom Bildschirm scannbar.
        val image = compose.onNodeWithContentDescription("GiroCode über", substring = true).performScrollTo()
            .captureToImage().asAndroidBitmap()
        assertThat(readQrCode(asSeenByCamera(image)).text).isEqualTo(RemindSamples.withPayment.giroCode)
    }

    @Test
    fun ohneZahlungsdaten() {
        show { Remind(RemindSamples.withoutPayment) }
        capture("no_payment")
    }

    @Test
    fun grosseSchrift() {
        show(fontScale = 2f) { Remind(RemindSamples.withPayment) }
        capture("girocode_font200")
        compose.onNodeWithText("Zahlungsdaten ändern").performScrollTo()
        capture("girocode_font200_end")
    }

    private fun form(name: String, form: PaymentForm, fontScale: Float = 1f) {
        show(fontScale) { PaymentDetailsContent(form, onEdit = {}, onSave = {}, onBack = {}) }
        capture(name)
    }

    @Test
    fun zahlungsdaten() = form("payment", PaymentForm.of(RemindSamples.payment))

    @Test
    fun zahlungsdatenMitFehlern() = form(
        "payment_errors",
        PaymentForm(iban = "DE88 3704 0044 0532 0130 00", payPal = "max muster", showErrors = true),
    )

    @Test
    fun zahlungsdatenGrosseSchrift() = form("payment_font200", PaymentForm.of(RemindSamples.payment), fontScale = 2f)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
