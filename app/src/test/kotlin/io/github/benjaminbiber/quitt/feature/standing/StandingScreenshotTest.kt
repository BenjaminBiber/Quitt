package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.feature.entry.RepeatSheetContent
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Reiter „Daueraufträge“ und Editor als Bild, dunkel und hell, unter `src/test/screenshots/standing_…`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class StandingScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, fontScale: Float = 1f, content: @Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = theme == "dark", content = content)
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/standing_${name}_$theme.png")
    }

    private fun list(name: String, state: StandingOrdersState, fontScale: Float = 1f) =
        capture(name, fontScale) { StandingOrdersContent(state, onAnswer = { _, _ -> }, onOpen = {}, onAdd = {}) }

    private fun editor(name: String, state: StandingOrderEditorState, fontScale: Float = 1f) =
        capture(name, fontScale) { StandingOrderEditorContent(state, StandingOrderEditorActions()) }

    private fun newOrder(): StandingOrderEditorState {
        val people = StandingSamples.people()
        val draft = StandingOrderDraft(
            recurrence = RecurrenceInput(start = LocalDate.of(2027, 1, 31)),
            personId = people.single { it.name == "Tom Kern" }.id,
            owedToMe = false,
            amount = AmountInput("10"),
            title = "Garage",
            category = Category.HOME,
        )
        return StandingOrderEditorState(draft = draft, today = StandingSamples.today, people = people)
    }

    private fun editing(): StandingOrderEditorState {
        val order = StandingSamples.orders().single { it.title == "Handyvertrag" }
        val draft = StandingOrderDraft.of(order) { it.name }
            .copy(recurrence = RecurrenceInput.of(order.recurrence).copy(start = LocalDate.of(2026, 9, 15)))
        return StandingOrderEditorState(
            draft = draft,
            today = StandingSamples.today,
            order = order.copy(processedUntil = null),
            editing = true,
            people = StandingSamples.people(),
        )
    }

    @Test
    fun bildvorlage() = list("mockup", StandingSamples.mockupState())

    /** Höher als ein Handy, damit „Pausiert“ und „Beendet“ mit aufs Bild passen. */
    @Test
    @Config(qualifiers = "w392dp-h1300dp-420dpi")
    fun alleAbschnitte() = list("sections", StandingSamples.allSectionsState())

    @Test
    fun leer() = list("empty", StandingOrdersState.Empty)

    @Test
    fun grosseSchrift() = list("mockup_font200", StandingSamples.mockupState(), fontScale = 2f)

    @Test
    fun editorNeu() = editor("editor_new", newOrder())

    @Test
    @Config(qualifiers = "w392dp-h1300dp-420dpi")
    fun editorAendern() = editor("editor_edit", editing())

    @Test
    @Config(qualifiers = "w392dp-h2400dp-420dpi")
    fun editorGrosseSchrift() = editor("editor_new_font200", newOrder(), fontScale = 2f)

    @Test
    fun wiederholenBeimAnschreiben() = capture("repeat_sheet") {
        // Der Abstand oben steht für den Griff des Blatts.
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.padding(top = 24.dp)) {
                RepeatSheetContent(
                    initial = RecurrenceInput(start = StandingSamples.today, end = RecurrenceEndKind.AFTER),
                    today = StandingSamples.today,
                    onApply = {},
                    onRemove = {},
                )
            }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
