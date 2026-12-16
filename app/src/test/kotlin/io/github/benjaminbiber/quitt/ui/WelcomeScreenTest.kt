package io.github.benjaminbiber.quitt.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class WelcomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `zeigt Namen und Leitsatz im dunklen Theme`() {
        compose.setContent {
            QuittTheme(darkTheme = true) { WelcomeScreen() }
        }

        compose.onNodeWithText("Quitt").assertIsDisplayed()
        compose.onNodeWithText("Wer schuldet wem was, bis ihr quitt seid.").assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/welcome_dark.png")
    }
}
