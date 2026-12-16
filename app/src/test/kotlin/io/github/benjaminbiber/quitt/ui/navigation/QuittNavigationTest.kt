package io.github.benjaminbiber.quitt.ui.navigation

import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import kotlin.reflect.KClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class QuittNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navController: NavHostController

    private fun startApp() {
        compose.setContent {
            navController = rememberNavController()
            QuittTheme(darkTheme = true) { QuittApp(navController = navController) }
        }
    }

    private fun assertCurrent(route: KClass<out Route>) {
        compose.runOnIdle {
            assertThat(navController.currentDestination?.hasRoute(route)).isTrue()
        }
    }

    @Test
    fun `startet auf der Übersicht mit unterer Leiste`() {
        startApp()

        assertCurrent(Route.Overview::class)
        compose.onNodeWithText("Daueraufträge").assertIsDisplayed()
        compose.onNodeWithText("Auswertung").assertIsDisplayed()
    }

    @Test
    fun `Reiter wechseln und behalten ihren Zustand`() {
        startApp()

        compose.onNodeWithText("Daueraufträge").performClick()
        assertCurrent(Route.StandingOrders::class)
        compose.onNodeWithText("Auswertung").performClick()
        assertCurrent(Route.Insights::class)

        // Auf der Übersicht eine Unterseite öffnen, dann den Reiter wechseln und zurückkehren.
        compose.onNodeWithText("Übersicht").performClick()
        compose.runOnIdle { navController.navigate(Route.PersonDetail(personId = 7)) }
        assertCurrent(Route.PersonDetail::class)
        compose.runOnIdle { navController.openTab(Route.Insights) }
        assertCurrent(Route.Insights::class)
        compose.onNodeWithText("Übersicht").performClick()

        assertCurrent(Route.PersonDetail::class)
        compose.onNodeWithText("Person").assertIsDisplayed()
    }

    @Test
    fun `jede Seite öffnet ihren Platzhalter und zurück führt zur vorigen Seite`() {
        val pages = listOf(
            Route.PersonDetail(personId = 1) to "Person",
            Route.EntryEditor() to "Anschreiben",
            Route.EntryEditor(personId = 1, entryId = 2) to "Buchung ändern",
            Route.StandingOrderEditor() to "Dauerauftrag",
            Route.StandingOrderEditor(orderId = 3, personId = 1) to "Dauerauftrag",
            Route.Settle(personId = 1) to "Quitt machen",
            Route.Remind(personId = 1) to "Erinnern",
            Route.PaymentDetailsEditor to "Zahlungsdaten",
            Route.SettingsPage to "Einstellungen",
            Route.BackupPage to "Sicherung",
        )
        startApp()
        // Zwischenschritt, damit „zurück“ nicht nur zum Start führt.
        compose.onNodeWithText("Daueraufträge").performClick()

        pages.forEach { (route, title) ->
            compose.runOnIdle { navController.navigate(route) }
            // „Anschreiben“ steht als Titel und auf dem Knopf.
            compose.onAllNodesWithText(title).onFirst().assertIsDisplayed()
            compose.onAllNodesWithText("Übersicht").assertCountEquals(0)

            compose.onAllNodes(hasText("Zurück") or hasContentDescription("Zurück")).onFirst().performClick()
            assertCurrent(Route.StandingOrders::class)
        }
    }

    @Test
    fun `Deep Links öffnen Daueraufträge und neuen Eintrag`() {
        startApp()

        compose.runOnIdle { navController.navigate(Uri.parse(DEEP_LINK_STANDING_ORDERS)) }
        assertCurrent(Route.StandingOrders::class)
        compose.runOnIdle { navController.navigate(Uri.parse(DEEP_LINK_NEW_ENTRY)) }
        assertCurrent(Route.EntryEditor::class)
    }
}
