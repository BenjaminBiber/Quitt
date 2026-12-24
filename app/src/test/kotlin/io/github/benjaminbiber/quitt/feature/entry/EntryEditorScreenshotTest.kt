package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Editor und Teilen-Blatt, dunkel und hell, unter `src/test/screenshots/entry_<name>_<theme>.png`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class EntryEditorScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, prepare: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent { QuittTheme(darkTheme = theme == "dark", content = content) }
        prepare()
        compose.onRoot().captureRoboImage("src/test/screenshots/entry_${name}_$theme.png")
    }

    private fun page(name: String, state: EntryEditorState, prepare: () -> Unit = {}) = capture(name, prepare) {
        EntryEditorContent(
            state,
            EntryEditorActions(
                onRepeat = if (state.editing ||
                    state.distributing
                ) {
                    null
                } else {
                    ({})
                },
            ),
        )
    }

    /** Der Abstand oben steht für den Griff des Blatts. */
    private fun sheet(name: String, state: EntryEditorState) = capture(name) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.padding(top = 24.dp)) { SplitSheetContent(state, onChange = {}, onDone = {}) }
        }
    }

    @Test
    fun bildvorlage() = page("mockup", EntrySamples.mockup)

    @Test
    fun leer() = page("empty", EntrySamples.empty)

    @Test
    fun proPerson() = page("each", EntrySamples.each)

    @Test
    fun einePerson() = page("single", EntrySamples.single)

    @Test
    fun summePasstNicht() = page("unbalanced", EntrySamples.unbalanced)

    @Test
    fun aendern() = page("edit", EntrySamples.editing)

    @Test
    fun anschaffungAufteilen() = page("distribute", EntrySamples.distributing)

    @Test
    fun titelTippen() = page("title", EntrySamples.single) { compose.onNodeWithText("Titel").performClick() }

    @Test
    fun blattGleich() = sheet("sheet_equal", EntrySamples.mockup)

    @Test
    fun blattAnteile() = sheet(
        "sheet_shares",
        EntrySamples.mockup.copy(draft = EntrySamples.mockup.draft.copy(splitKind = SplitKind.SHARES)),
    )

    @Test
    fun blattFesteBetraege() = sheet("sheet_exact", EntrySamples.unbalanced)

    @Test
    @Config(qualifiers = "w392dp-h844dp-420dpi", fontScale = 2f)
    fun grosseSchrift() = page("font200", EntrySamples.single)

    @Test
    @Config(qualifiers = "w392dp-h844dp-420dpi", fontScale = 2f)
    fun blattAnteileGrosseSchrift() = sheet(
        "sheet_shares_font200",
        EntrySamples.mockup.copy(draft = EntrySamples.mockup.draft.copy(splitKind = SplitKind.SHARES)),
    )

    @Test
    @Config(qualifiers = "w392dp-h844dp-420dpi", fontScale = 2f)
    fun blattFesteBetraegeGrosseSchrift() = sheet("sheet_exact_font200", EntrySamples.unbalanced)

    @Test
    @Config(qualifiers = "w844dp-h392dp-land-420dpi")
    fun quer() = page("landscape", EntrySamples.single)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
