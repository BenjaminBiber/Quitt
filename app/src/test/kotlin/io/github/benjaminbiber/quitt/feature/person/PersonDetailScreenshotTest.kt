package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.feature.loan.LoanSamples
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Seite „Person“ als Bild, dunkel und hell, unter `src/test/screenshots/person_<zustand>_<theme>.png`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class PersonDetailScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, state: PersonDetailState, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = theme == "dark") {
                    PersonDetailContent(state, lastDeleted = null, actions = PersonDetailActions())
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/person_${name}_$theme.png")
    }

    @Test
    fun bekommst() = capture("incoming", PersonSamples.state())

    @Test
    fun schuldest() = capture("outgoing", PersonSamples.state(balanceCents = -39_50, name = "Tom Kern"))

    @Test
    fun quitt() = capture("settled", PersonSamples.state(balanceCents = 0))

    @Test
    fun langerNameUndHoherBetrag() =
        capture("long", PersonSamples.state(balanceCents = 12_345_67, name = "Maximiliane Oberhausen-Lindenthal"))

    @Test
    fun ausgeliehen() = capture(
        "loans",
        PersonSamples.state().copy(openLoans = LoanSamples.open, returnedLoans = LoanSamples.all.takeLast(1)),
    )

    @Test
    fun grosseSchrift() = capture("incoming_font200", PersonSamples.state(), fontScale = 2f)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
