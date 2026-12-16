package io.github.benjaminbiber.quitt.feature.picker

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonPickerContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions = PersonPickerActions(
        onGrantPermission = { calls += "grant" },
        onPickSingleContact = { calls += "pick" },
        onOpenSettings = { calls += "settings" },
        onConfirm = { calls += "confirm" },
        onCreate = { calls += "create:$it" },
        onItemClick = { calls += "item:${it.name}" },
    )

    private fun show(
        permission: ContactPermission,
        state: PersonPickerUiState = PickerSamples.state,
        multiple: Boolean = true,
    ) {
        compose.setContent {
            QuittTheme(darkTheme = true) { PersonPickerContent(state, multiple, permission, actions) }
        }
    }

    @Test
    fun `noch nicht gefragt erklärt und fragt erst nach dem Antippen`() {
        show(ContactPermission.NotAsked)

        compose.onNodeWithText("Deine Kontakte verlassen das Handy nicht", substring = true).assertExists()
        assertThat(calls).isEmpty()
        compose.onNodeWithText("Kontakte freigeben").performClick()
        assertThat(calls).containsExactly("grant")
    }

    @Test
    fun `abgelehnt bietet Systemauswahl und Namen, aber keine Einstellungen`() {
        show(ContactPermission.Denied)

        compose.onNodeWithText("Einzelnen Kontakt wählen").performClick()
        compose.onNodeWithText("Nur Namen eingeben").assertExists()
        compose.onAllNodesWithText("In den Einstellungen freigeben").assertCountEquals(0)
        assertThat(calls).containsExactly("pick")
    }

    @Test
    fun `nach dauerhafter Ablehnung führt ein Knopf in die App-Einstellungen`() {
        show(ContactPermission.DeniedPermanently)

        compose.onNodeWithText("In den Einstellungen freigeben").performClick()
        assertThat(calls).containsExactly("settings")
    }

    @Test
    fun `Nur Namen eingeben legt eine Person mit Namen an`() {
        show(ContactPermission.Denied)

        compose.onNodeWithText("Nur Namen eingeben").performClick()
        compose.onNodeWithText("Name").performTextInput("Tom Kern")
        compose.onNodeWithText("Anlegen").performClick()
        assertThat(calls).containsExactly("create:Tom Kern")
    }

    @Test
    fun `mit Berechtigung keine Knöpfe zur Berechtigung`() {
        show(ContactPermission.Granted)

        compose.onAllNodesWithText("Kontakte freigeben").assertCountEquals(0)
        compose.onAllNodesWithText("Einzelnen Kontakt wählen").assertCountEquals(0)
    }

    @Test
    fun `Auswahl erscheint als Chips und der Knopf nennt die Zahl`() {
        show(ContactPermission.Granted)

        compose.onNodeWithText("2 Personen übernehmen").performClick()
        assertThat(calls).containsExactly("confirm")
    }

    @Test
    fun `ohne Treffer steht oben das Anlegen`() {
        show(ContactPermission.Granted, PersonPickerUiState(query = "Lena", createName = "Lena"))

        compose.onNodeWithText("„Lena“ als neue Person anlegen").performClick()
        assertThat(calls).containsExactly("create:Lena")
    }
}
