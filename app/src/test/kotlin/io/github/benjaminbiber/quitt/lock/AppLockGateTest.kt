package io.github.benjaminbiber.quitt.lock

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class AppLockGateTest {
    @get:Rule
    val compose = createComposeRule()

    private var locked by mutableStateOf(true)
    private var result: AuthResult = AuthResult.Cancelled
    private var asked = 0

    private fun show() = compose.setContent {
        QuittTheme(darkTheme = true) {
            AppLockGate(
                locked = locked,
                authenticate = {
                    asked++
                    result
                },
                onUnlocked = { locked = false },
                onNotUnlocked = {},
            ) {
                var taps by rememberSaveable { mutableIntStateOf(0) }
                Column {
                    Text("Lena Maurer 96,40 €")
                    Button(onClick = { taps++ }) { Text("Getippt: $taps") }
                }
            }
        }
    }

    @Test
    fun `Abbruch lässt den Sperrbildschirm stehen und fragt nicht von selbst erneut`() {
        show()

        compose.onNodeWithText("Entsperren").assertIsDisplayed()
        compose.onNodeWithText("Lena", substring = true).assertDoesNotExist()
        compose.runOnIdle { assertThat(asked).isEqualTo(1) }

        result = AuthResult.Success
        compose.onNodeWithText("Entsperren").performClick()

        compose.onNodeWithText("Lena", substring = true).assertIsDisplayed()
        compose.runOnIdle { assertThat(asked).isEqualTo(2) }
    }

    @Test
    fun `ein Fehler des Systems steht auf dem Sperrbildschirm`() {
        result = AuthResult.Failed("Zu viele Versuche.")
        show()

        compose.onNodeWithText("Zu viele Versuche.").assertIsDisplayed()
    }

    @Test
    fun `Eingaben überstehen eine Sperre, und die nächste Sperre fragt wieder von selbst`() {
        locked = false
        show()
        compose.onNodeWithText("Getippt: 0").performClick()

        compose.runOnIdle { locked = true }
        compose.onNodeWithText("Getippt", substring = true).assertDoesNotExist()
        compose.runOnIdle { assertThat(asked).isEqualTo(1) }

        compose.runOnIdle { locked = false }
        compose.onNodeWithText("Getippt: 1").assertIsDisplayed()

        result = AuthResult.Success
        compose.runOnIdle { locked = true }
        compose.onNodeWithText("Getippt: 1").assertIsDisplayed()
        compose.runOnIdle { assertThat(asked).isEqualTo(2) }
    }

    private fun capture(name: String, dark: Boolean, error: String? = null) {
        compose.setContent { QuittTheme(darkTheme = dark) { LockScreen(error = error, onUnlock = {}) } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `Bild dunkel`() = capture("lock_dark", dark = true)

    @Test
    fun `Bild hell`() = capture("lock_light", dark = false)

    @Test
    @Config(qualifiers = "w411dp-h891dp-420dpi", fontScale = 2f)
    fun `Bild mit Schriftgröße 200 Prozent`() =
        capture("lock_font200", dark = true, error = "Zu viele Versuche. Versuch es später noch einmal.")
}
