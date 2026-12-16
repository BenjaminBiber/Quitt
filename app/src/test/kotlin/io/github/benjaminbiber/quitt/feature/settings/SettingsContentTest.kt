package io.github.benjaminbiber.quitt.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.data.settings.PaymentDetails
import io.github.benjaminbiber.quitt.data.settings.Settings
import io.github.benjaminbiber.quitt.data.settings.ThemeMode
import io.github.benjaminbiber.quitt.lock.AuthAvailability
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class SettingsContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val payment = PaymentDetails("Max Beispiel", "DE89370400440532013000", "")
    private val lockSwitch = isToggleable() and hasText("App sperren")
    private var theme: ThemeMode? = null
    private var lock: Boolean? = null
    private var numberPad: NumberPad? = null

    private fun show(
        settings: Settings = Settings(theme = ThemeMode.DARK, appLock = true, payment = payment),
        availability: AuthAvailability = AuthAvailability.Available,
        dark: Boolean = true,
    ) = compose.setContent {
        QuittTheme(darkTheme = dark) {
            SettingsContent(
                state = SettingsState(settings, availability),
                lockError = null,
                version = "1.2.3",
                actions = SettingsActions(
                    onTheme = { theme = it },
                    onNumberPad = { numberPad = it },
                    onLock = { lock = it },
                ),
            )
        }
    }

    private fun capture(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")

    @Test
    fun `Bild dunkel`() {
        show()
        capture("settings_dark")
    }

    @Test
    fun `Bild hell`() {
        show(Settings(theme = ThemeMode.LIGHT), dark = false)
        capture("settings_light")
    }

    @Test
    fun `Bild ohne Gerätesperre`() {
        show(Settings.DEFAULT, AuthAvailability.NoDeviceLock)
        capture("settings_no_device_lock")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-420dpi", fontScale = 2f)
    fun `Bilder mit Schriftgröße 200 Prozent`() {
        show()
        capture("settings_font200")
        compose.onNodeWithText("Quitt hat keinen Zugriff aufs Internet.").performScrollTo()
        capture("settings_font200_end")
    }

    @Test
    fun `Bild der Lizenzen`() {
        compose.setContent { QuittTheme(darkTheme = true) { LicensesPage(onBack = {}) } }
        compose.onNodeWithText("Bibliotheken").assertExists()
        capture("settings_licenses")
    }

    @Test
    fun `zeigt Wahl, gekürzte IBAN, Version und das Versprechen ohne Internet`() {
        show()

        compose.onNodeWithText("Dunkel").assertIsSelected()
        compose.onNode(lockSwitch).assertIsOn()
        compose.onNodeWithText("DE89 … 3000", substring = true).assertExists()
        compose.onNodeWithText("1.2.3", substring = true).assertExists()
        compose.onNodeWithText("Quitt hat keinen Zugriff aufs Internet.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `Antippen meldet Design und Schalter`() {
        show(Settings.DEFAULT)

        compose.onNodeWithText("Noch nichts hinterlegt", substring = true).assertExists()
        compose.onNodeWithText("Hell").performClick()
        compose.onNode(lockSwitch).assertIsOff().performClick()

        compose.runOnIdle {
            assertThat(theme).isEqualTo(ThemeMode.LIGHT)
            assertThat(lock).isTrue()
        }
    }

    @Test
    fun `Zahlenfeld zeigt die Wahl und meldet die neue`() {
        show(Settings.DEFAULT)

        compose.onNodeWithText("Mit dem Zahlenfeld in Quitt").assertIsSelected()
        compose.onNodeWithText("Mit der Tastatur von Android").performClick()

        compose.runOnIdle { assertThat(numberPad).isEqualTo(NumberPad.ANDROID) }
    }

    @Test
    fun `ohne Gerätesperre ist der Schalter aus und erklärt warum`() {
        show(Settings.DEFAULT, AuthAvailability.NoDeviceLock)

        compose.onNode(lockSwitch).assertIsOff().assertIsNotEnabled()
        compose.onNodeWithText("Dein Gerät hat keine Bildschirmsperre.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `Ausschalten geht auch, wenn die Anmeldung gerade gestört ist`() {
        show(availability = AuthAvailability.TemporarilyUnavailable)

        compose.onNode(lockSwitch).assertIsOn().assertIsEnabled()
    }
}
