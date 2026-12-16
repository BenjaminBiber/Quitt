package io.github.benjaminbiber.quitt.ui.navigation

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.await
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class QuittAppScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navController: NavHostController

    private fun capture(dark: Boolean, name: String, route: Route? = null) {
        compose.setContent {
            navController = rememberNavController()
            QuittTheme(darkTheme = dark) { QuittApp(navController = navController) }
        }
        if (route != null) compose.runOnIdle { navController.navigate(route) }
        // Erst wenn Datenbank und Einstellungen geantwortet haben, steht etwas auf der Seite.
        val loaded = if (route == null) "Noch nichts angeschrieben" else "Aussehen"
        compose.await {
            compose.onAllNodes(hasText(loaded, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `Rahmen dunkel`() = capture(dark = true, name = "navigation_overview_dark")

    @Test
    fun `Rahmen hell`() = capture(dark = false, name = "navigation_overview_light")

    @Test
    fun `Unterseite dunkel`() = capture(dark = true, name = "navigation_page_dark", route = Route.SettingsPage)

    @Test
    fun `Unterseite hell`() = capture(dark = false, name = "navigation_page_light", route = Route.SettingsPage)

    @Test
    @Config(qualifiers = "w411dp-h891dp-420dpi", fontScale = 2f)
    fun `Rahmen mit Schriftgröße 200 Prozent`() = capture(dark = true, name = "navigation_overview_font200")
}
