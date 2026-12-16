package io.github.benjaminbiber.quitt.feature.picker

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

/** Picker in jedem Berechtigungszustand, dunkel und hell, unter `src/test/screenshots/picker_<name>_<theme>.png`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class PersonPickerScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(
        name: String,
        permission: ContactPermission,
        state: PersonPickerUiState,
        multiple: Boolean = true,
        fontScale: Float = 1f,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = theme == "dark") {
                    PersonPickerContent(state, multiple, permission, PersonPickerActions())
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/picker_${name}_$theme.png")
    }

    @Test
    fun liste() = capture("granted", ContactPermission.Granted, PickerSamples.state)

    @Test
    fun nichtGefragt() = capture("not_asked", ContactPermission.NotAsked, PickerSamples.empty, multiple = false)

    @Test
    fun dauerhaftAbgelehnt() =
        capture("denied_permanently", ContactPermission.DeniedPermanently, PickerSamples.empty, multiple = false)

    @Test
    fun anlegen() = capture(
        "create",
        ContactPermission.Granted,
        PersonPickerUiState(query = "Lena", createName = "Lena"),
        multiple = false,
    )

    @Test
    fun grosseSchrift() = capture("font200", ContactPermission.DeniedPermanently, PickerSamples.state, fontScale = 2f)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
