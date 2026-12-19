package io.github.benjaminbiber.quitt.feature.loan

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Editor „Verleihen“ als Bild, dunkel und hell, unter `src/test/screenshots/loan_<zustand>_<theme>.png`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class LoanEditorScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, state: LoanEditorState, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = theme == "dark") { LoanEditorContent(state, LoanEditorActions()) }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/loan_${name}_$theme.png")
    }

    @Test
    fun neu() = capture("new", LoanSamples.fresh)

    @Test
    fun ausgefuellt() = capture("filled", LoanSamples.filled)

    @Test
    fun ohnePerson() = capture("empty", LoanSamples.empty)

    @Test
    fun aendern() = capture("edit", LoanSamples.editing)

    @Test
    fun zurueck() = capture("returned", LoanSamples.returned)

    @Test
    fun fotoUnlesbar() = capture("photo_failed", LoanSamples.filled.copy(photo = PhotoState.FAILED))

    @Test
    fun grosseSchrift() = capture("filled_font200", LoanSamples.filled, fontScale = 2f)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
