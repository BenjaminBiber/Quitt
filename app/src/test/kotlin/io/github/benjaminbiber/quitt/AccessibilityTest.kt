package io.github.benjaminbiber.quitt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.reminder.ReminderTone
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import io.github.benjaminbiber.quitt.data.settings.Settings
import io.github.benjaminbiber.quitt.feature.backup.BackupActions
import io.github.benjaminbiber.quitt.feature.backup.BackupContent
import io.github.benjaminbiber.quitt.feature.backup.BackupState
import io.github.benjaminbiber.quitt.feature.entry.EntryEditorActions
import io.github.benjaminbiber.quitt.feature.entry.EntryEditorContent
import io.github.benjaminbiber.quitt.feature.entry.EntrySamples
import io.github.benjaminbiber.quitt.feature.entry.SplitKind
import io.github.benjaminbiber.quitt.feature.entry.SplitSheetContent
import io.github.benjaminbiber.quitt.feature.loan.LoanEditorActions
import io.github.benjaminbiber.quitt.feature.loan.LoanEditorContent
import io.github.benjaminbiber.quitt.feature.loan.LoanSamples
import io.github.benjaminbiber.quitt.feature.overview.OverviewContent
import io.github.benjaminbiber.quitt.feature.overview.OverviewViewModel
import io.github.benjaminbiber.quitt.feature.person.PersonDetailActions
import io.github.benjaminbiber.quitt.feature.person.PersonDetailContent
import io.github.benjaminbiber.quitt.feature.person.PersonSamples
import io.github.benjaminbiber.quitt.feature.picker.ContactPermission
import io.github.benjaminbiber.quitt.feature.picker.PersonPickerActions
import io.github.benjaminbiber.quitt.feature.picker.PersonPickerContent
import io.github.benjaminbiber.quitt.feature.picker.PickerSamples
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseDetailActions
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseDetailContent
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseEditorActions
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseEditorContent
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseItemEditorActions
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseItemEditorContent
import io.github.benjaminbiber.quitt.feature.purchase.PurchaseSamples
import io.github.benjaminbiber.quitt.feature.purchase.PurchasesContent
import io.github.benjaminbiber.quitt.feature.remind.PaymentDetailsContent
import io.github.benjaminbiber.quitt.feature.remind.PaymentForm
import io.github.benjaminbiber.quitt.feature.remind.RemindActions
import io.github.benjaminbiber.quitt.feature.remind.RemindContent
import io.github.benjaminbiber.quitt.feature.remind.RemindSamples
import io.github.benjaminbiber.quitt.feature.settings.SettingsActions
import io.github.benjaminbiber.quitt.feature.settings.SettingsContent
import io.github.benjaminbiber.quitt.feature.settings.SettingsState
import io.github.benjaminbiber.quitt.feature.settle.SettleActions
import io.github.benjaminbiber.quitt.feature.settle.SettleContent
import io.github.benjaminbiber.quitt.feature.settle.SettleOthersContent
import io.github.benjaminbiber.quitt.feature.settle.SettleSamples
import io.github.benjaminbiber.quitt.feature.settle.SettleState
import io.github.benjaminbiber.quitt.feature.standing.StandingOrdersContent
import io.github.benjaminbiber.quitt.feature.standing.StandingSamples
import io.github.benjaminbiber.quitt.lock.AuthAvailability
import io.github.benjaminbiber.quitt.ui.components.GalleryPeople
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Auf jeder Seite hat jedes Bedienelement eine Ansage und 48 dp Platz, bei normaler und doppelter Schriftgröße
 * (NFR-04). Den Kontrast prüft `ContrastTest`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class AccessibilityTest(private val fontScale: Float) {
    @get:Rule
    val compose = createComposeRule()

    private fun problems(content: @Composable () -> Unit): List<String> {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = true, content = content)
            }
        }
        compose.waitForIdle()
        return compose.accessibilityProblems()
    }

    private fun check(content: @Composable () -> Unit) = assertThat(problems(content)).isEmpty()

    /** Ohne diese Probe wüsste niemand, ob die Prüfung überhaupt etwas findet. */
    @Test
    fun `zu kleine Flächen und fehlende Ansagen fallen auf`() {
        val found = problems {
            Column {
                Box(Modifier.size(20.dp).clickable {})
                Text("Daneben", Modifier.size(20.dp).clickable {})
            }
        }

        assertThat(found).hasSize(3)
        assertThat(found.count { "ohne Ansage" in it }).isEqualTo(1)
        assertThat(found.count { "zu klein" in it }).isEqualTo(2)
    }

    @Test
    fun `Übersicht`() = check {
        OverviewContent(
            state = OverviewViewModel.buildState(
                GalleryPeople.balances(Fixtures.today),
                OverviewSort.AMOUNT,
                Fixtures.today,
                LoanSamples.open,
            ),
            onPerson = {},
            onAdd = {},
            onSettings = {},
            onSort = {},
            onLend = {},
            onLoan = {},
        )
    }

    @Test
    fun `Person`() = check {
        val state =
            PersonSamples.state().copy(openLoans = LoanSamples.open, returnedLoans = LoanSamples.all.takeLast(1))
        PersonDetailContent(state, null, PersonDetailActions())
    }

    @Test
    fun `Verleihen`() = check { LoanEditorContent(LoanSamples.filled, LoanEditorActions()) }

    @Test
    fun `Ausgeliehenes ändern`() = check { LoanEditorContent(LoanSamples.editing, LoanEditorActions()) }

    @Test
    fun `Verleihen ohne Person`() = check { LoanEditorContent(LoanSamples.empty, LoanEditorActions()) }

    @Test
    fun `Personen wählen`() = check {
        PersonPickerContent(PickerSamples.state, true, ContactPermission.Granted, PersonPickerActions())
    }

    @Test
    fun `Anschreiben`() = check { EntryEditorContent(EntrySamples.mockup, EntryEditorActions(onRepeat = {})) }

    @Test
    fun `Anschaffungen`() = check {
        PurchasesContent(PurchaseSamples.list, onAdd = {}, onOpen = {}, onDistribute = {})
    }

    @Test
    fun `Anschaffung ändern`() = check {
        PurchaseEditorContent(PurchaseSamples.distributed, PurchaseEditorActions())
    }

    @Test
    fun `Anschaffung mit Positionen`() = check {
        PurchaseDetailContent(PurchaseSamples.detail(PurchaseSamples.collecting), PurchaseDetailActions())
    }

    @Test
    fun `Position ändern`() = check {
        PurchaseItemEditorContent(PurchaseSamples.itemEditing, PurchaseItemEditorActions())
    }

    @Test
    fun `Anschaffung aufteilen`() = check { EntryEditorContent(EntrySamples.distributing, EntryEditorActions()) }

    @Test
    fun `Teilen nach Anteilen`() = check {
        val draft = EntrySamples.mockup.draft.copy(splitKind = SplitKind.SHARES)
        SplitSheetContent(EntrySamples.mockup.copy(draft = draft), onChange = {}, onDone = {})
    }

    @Test
    fun `Daueraufträge`() = check {
        StandingOrdersContent(StandingSamples.allSectionsState(), onAnswer = { _, _ -> }, onOpen = {}, onAdd = {})
    }

    @Test
    fun `Quitt machen`() = check { SettleContent(SettleSamples.input(partial = "20"), SettleActions()) }

    @Test
    fun `Quitt machen, auch für andere`() = check {
        SettleContent(SettleSamples.withOthers(partial = "50"), SettleActions())
    }

    @Test
    fun `Blatt „Für wen noch“`() = check {
        SettleOthersContent(SettleSamples.withOthers(partial = "50"), SettleActions(), onDone = {})
    }

    @Test
    fun `Quitt`() = check { SettleContent(SettleState.Settled(SettleSamples.input()), SettleActions()) }

    @Test
    fun `Erinnern`() = check {
        RemindContent(
            state = RemindSamples.withoutPayment,
            tone = ReminderTone.CASUAL,
            editedText = null,
            attachGiroCode = false,
            giroCode = null,
            actions = RemindActions(),
        )
    }

    @Test
    fun `Zahlungsdaten`() = check {
        PaymentDetailsContent(PaymentForm.of(RemindSamples.payment), onEdit = {}, onSave = {}, onBack = {})
    }

    @Test
    fun `Einstellungen`() = check {
        SettingsContent(
            state = SettingsState(Settings.DEFAULT, AuthAvailability.Available),
            lockError = null,
            version = "1.2.3",
            actions = SettingsActions(),
        )
    }

    @Test
    fun `Sicherung`() = check { BackupContent(BackupState(), BackupActions()) }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun fontScales() = listOf(1f, 2f)
    }
}
