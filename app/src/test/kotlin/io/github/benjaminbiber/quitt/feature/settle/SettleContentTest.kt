package io.github.benjaminbiber.quitt.feature.settle

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class SettleContentTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf<SettleState>(SettleState.Loading)
    private val felt = mutableListOf<HapticFeedbackType>()
    private val haptics = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            felt += hapticFeedbackType
        }
    }

    private fun show(initial: SettleState, actions: SettleActions = SettleActions()) {
        state = initial
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                QuittTheme(darkTheme = true) { SettleContent(state, actions) }
            }
        }
    }

    /** Bei angehaltener Uhr muss die Änderung von Hand gemeldet werden, sonst fehlt sie im nächsten Bild. */
    private fun settle() = compose.runOnUiThread {
        state = SettleState.Settled(SettleSamples.input())
        Snapshot.sendApplyNotifications()
    }

    private fun statusBarIsDark(): Boolean = compose.runOnIdle {
        val window = compose.activity.window
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

    @Test
    fun `Überschrift nennt die Richtung`() {
        show(SettleSamples.input())
        compose.onNodeWithText("Lena gibt dir").assertIsDisplayed()
        compose.onNodeWithText("7").assertDoesNotExist()
        state = SettleSamples.input(name = "Tom Kern", cents = -39_50)
        compose.onNodeWithText("Du gibst Tom").assertIsDisplayed()
    }

    @Test
    fun `Teilbetrag zeigt Ziffernblock, Rest und Betrag im Knopf`() {
        val keys = mutableListOf<AmountKey>()
        show(SettleSamples.input(partial = "20"), SettleActions(press = { keys += it }))
        compose.onNodeWithText("Danach bleiben 76,40 € offen").assertIsDisplayed()
        compose.onNodeWithText("20,00 € buchen").assertIsEnabled()
        compose.onNodeWithText("7").performClick()
        assertThat(keys).containsExactly(AmountKey.Digit(7))
    }

    @Test
    fun `mit der Tastatur von Android meldet das Feld die ganze Eingabe`() {
        val typed = mutableListOf<AmountInput>()
        state = SettleSamples.input(partial = "2")
        compose.setContent {
            CompositionLocalProvider(LocalNumberPad provides NumberPad.ANDROID) {
                QuittTheme(darkTheme = true) { SettleContent(state, SettleActions(type = { typed += it })) }
            }
        }

        compose.onNodeWithText("7").assertDoesNotExist()
        compose.onNodeWithContentDescription("Betrag eintippen").performTextInput("0")

        compose.runOnIdle { assertThat(typed.last()).isEqualTo(AmountInput("20")) }
    }

    @Test
    fun `zu hoher Betrag sperrt den Knopf`() {
        show(SettleSamples.input(partial = "100"))
        compose.onNodeWithText("Höchstens 96,40 €, mehr ist nicht offen").assertIsDisplayed()
        compose.onNodeWithText("100,00 € buchen").assertIsNotEnabled()
    }

    @Test
    fun `Titel ist die Zahlungsart, sonst Rückzahlung`() {
        val titles = mutableListOf<String>()
        show(SettleSamples.input(), SettleActions(book = { title, _ -> titles += title }))
        compose.onNodeWithText("Quitt machen").performClick()
        state = SettleSamples.input().copy(method = SettleMethod.TRANSFER)
        compose.onNodeWithText("Quitt machen").performClick()
        assertThat(titles).containsExactly("Rückzahlung", "Überweisung").inOrder()
    }

    @Test
    fun `ohne andere mit offenem Saldo fehlt „Auch für andere“`() {
        show(SettleSamples.input())
        compose.onNodeWithText("Auch für andere").assertDoesNotExist()
    }

    @Test
    fun `Lena zahlt für Jonas einen Teil mit`() {
        val titles = mutableListOf<String>()
        val actions = SettleActions(
            toggleOther = { id -> change { changeOther(id) { it.copy(selected = !it.selected) } } },
            typeOther = { id, text -> change { changeOther(id) { it.copy(amount = AmountInput.typed(text)) } } },
            book = { title, forOthers -> titles += listOf(title, forOthers) },
        )
        show(SettleSamples.withOthers(selected = false), actions)

        compose.onNodeWithText("Auch für andere").performClick()
        compose.onNodeWithText("Für wen zahlt Lena noch?").assertIsDisplayed()
        compose.onNodeWithText("Jonas").performClick()
        compose.onNodeWithText("Danach quitt").assertIsDisplayed()
        compose.onNodeWithContentDescription("Betrag für Jonas").performTextInput("50")
        compose.onNodeWithText("Danach 41,30\u00A0€ offen").assertIsDisplayed()
        compose.onNodeWithText("Fertig").performClick()

        compose.onNodeWithText("+ 50,00\u00A0€ für Jonas").assertIsDisplayed()
        compose.onNodeWithText("Zusammen 146,40\u00A0€").assertIsDisplayed()
        compose.onNodeWithText("146,40\u00A0€ buchen").performClick()
        assertThat(titles).containsExactly("Rückzahlung", "Rückzahlung über Lena").inOrder()
    }

    private fun change(transform: SettleState.Input.() -> SettleState.Input) {
        state = (state as SettleState.Input).transform()
    }

    @Test
    fun `Datum öffnet den Kalender und übernimmt den Tag`() {
        val dates = mutableListOf<java.time.LocalDate>()
        val input = SettleSamples.input()
        show(input, SettleActions(selectDate = { dates += it }))
        compose.onNodeWithText("Heute").performClick()
        compose.onNodeWithText("Übernehmen").performClick()
        assertThat(dates).containsExactly(input.today)
    }

    @Test
    fun `Quitt wächst über die Eingabe, vibriert erst im Lot und führt zurück`() {
        var back = 0
        show(SettleSamples.input(), SettleActions(back = { back++ }))
        compose.waitForIdle()
        assertThat(statusBarIsDark()).isFalse()

        compose.mainClock.autoAdvance = false
        settle()
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("Quitt!").assertExists()
        compose.onNodeWithText("Quitt machen").assertExists()
        compose.mainClock.advanceTimeBy(400)
        compose.onNodeWithText("Quitt machen").assertDoesNotExist()
        assertThat(felt).isEmpty()

        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Quitt!").assertIsDisplayed()
        compose.onNodeWithText("Lena und du seid wieder im Lot. 96,40 € sind ausgeglichen.").assertIsDisplayed()
        assertThat(statusBarIsDark()).isTrue()
        assertThat(felt).containsExactly(HapticFeedbackType.Confirm)
        compose.onNodeWithText("Schön").performClick()
        assertThat(back).isEqualTo(1)
    }

    @Test
    fun `ohne Animationen steht sofort der Endzustand da`() {
        Settings.Global.putFloat(
            compose.activity.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        show(SettleSamples.input())
        compose.waitForIdle()

        compose.mainClock.autoAdvance = false
        settle()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }

        compose.onNodeWithText("Quitt!").assertIsDisplayed()
        compose.onNodeWithText("Quitt machen").assertDoesNotExist()
        assertThat(felt).containsExactly(HapticFeedbackType.Confirm)
    }
}
