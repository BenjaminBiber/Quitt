package io.github.benjaminbiber.quitt.feature.backup

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class BackupContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: BackupState) = compose.setContent {
        QuittTheme {
            BackupContent(
                state,
                BackupActions(
                    onSave = { calls += "save" },
                    onRestore = { calls += "restore" },
                    onCsv = { calls += "csv" },
                    onConfirm = { calls += "confirm" },
                    onCancel = { calls += "cancel" },
                ),
            )
        }
    }

    @Test
    fun `nennt, was fehlt, und dass die Datei offen lesbar ist`() {
        show(BackupState())

        compose.onNodeWithText("Einstellungen und Zahlungsdaten sind nicht enthalten", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithText("Die Datei ist nicht verschlüsselt. Leg sie an einen Ort, dem du vertraust.")
            .assertIsDisplayed()
        compose.onNodeWithText("Sicherung speichern").performClick()
        compose.onNodeWithText("Sicherung auswählen").performClick()
        compose.onNodeWithText("Als CSV speichern").performClick()
        assertThat(calls).containsExactly("save", "restore", "csv").inOrder()
    }

    @Test
    fun `die Vorschau nennt Anzahl und Datum und fragt nach`() {
        show(BackupState(preview = BackupPreview(12, 248, "16. Dezember")))

        compose.onNodeWithText(
            "12 Personen, 248 Buchungen vom 16. Dezember. Das ersetzt alles, was jetzt in Quitt steht.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Abbrechen").performClick()
        compose.onNodeWithText("Ersetzen").performClick()
        assertThat(calls).containsExactly("cancel", "confirm").inOrder()
    }

    @Test
    fun `nennt den Grund einer abgelehnten Datei`() {
        show(BackupState(message = BackupMessage.NEWER_VERSION))

        compose.onNodeWithText(
            "Diese Sicherung stammt aus einer neueren Version von Quitt. Bitte zuerst die App aktualisieren.",
        ).assertIsDisplayed()
    }

    @Test
    fun `während der Arbeit sind die Knöpfe gesperrt`() {
        show(BackupState(busy = true))

        compose.onNodeWithText("Sicherung speichern").assertIsNotEnabled()
        compose.onNodeWithText("Sicherung auswählen").assertIsNotEnabled()
    }
}
