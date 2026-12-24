package io.github.benjaminbiber.quitt.ui.navigation

import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.await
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

        compose.onNodeWithText("Anschaffungen").performClick()
        assertCurrent(Route.Purchases::class)
        compose.onNodeWithText("Daueraufträge").performClick()
        assertCurrent(Route.StandingOrders::class)
        compose.onNodeWithText("Auswertung").performClick()
        assertCurrent(Route.Insights::class)

        // Auf der Übersicht eine Unterseite öffnen, dann den Reiter wechseln und zurückkehren.
        compose.onNodeWithText("Übersicht").performClick()
        compose.runOnIdle { navController.navigate(Route.BackupPage) }
        assertCurrent(Route.BackupPage::class)
        compose.runOnIdle { navController.openTab(Route.Insights) }
        assertCurrent(Route.Insights::class)
        compose.onNodeWithText("Übersicht").performClick()

        assertCurrent(Route.BackupPage::class)
        compose.onNodeWithText("Sicherung").assertIsDisplayed()
    }

    @Test
    fun `jede Seite öffnet ihren Platzhalter und zurück führt zur vorigen Seite`() {
        // Fertige Seiten mit Hilt-ViewModel (Person, Erinnern, Zahlungsdaten, Quitt machen) fehlen hier: Dieser Test läuft ohne Hilt.
        val pages = listOf(
            Route.EntryEditor() to "Anschreiben",
            Route.EntryEditor(personId = 1, entryId = 2) to "Buchung ändern",
            Route.StandingOrderEditor() to "Neuer Dauerauftrag",
            Route.StandingOrderEditor(orderId = 3, personId = 1) to "Dauerauftrag ändern",
            Route.LoanEditor() to "Verleihen",
            Route.LoanEditor(personId = 1, loanId = 2) to "Ausgeliehen",
            Route.PurchaseEditor() to "Neue Anschaffung",
            Route.PurchaseEditor(purchaseId = 2) to "Anschaffung ändern",
            Route.PurchaseItemEditor(purchaseId = 2) to "Neue Position",
            Route.PurchaseItemEditor(purchaseId = 2, itemId = 3) to "Position ändern",
            Route.EntryEditor(purchaseId = 2) to "Aufteilen",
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

    /** Den Weg zu den Zahlungsdaten prüft `MainActivityTest`, weil die Seite Hilt braucht. */
    @Test
    fun `die Einstellungen führen zur Sicherung und zurück`() {
        startApp()
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        assertCurrent(Route.SettingsPage::class)

        compose.await { compose.onAllNodesWithText("Sicherung").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Sicherung").performScrollTo().performClick()
        assertCurrent(Route.BackupPage::class)
        compose.onNodeWithContentDescription("Zurück").performClick()
        assertCurrent(Route.SettingsPage::class)

        compose.onNodeWithContentDescription("Zurück").performClick()
        assertCurrent(Route.Overview::class)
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
