package io.github.benjaminbiber.quitt.feature.backup

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Seite „Sicherung“ als Bild unter `src/test/screenshots/backup_<zustand>_<theme>.png`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class BackupScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun show(state: BackupState, fontScale: Float = 1f) = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            QuittTheme(darkTheme = theme == "dark") { BackupContent(state, BackupActions()) }
        }
    }

    private fun path(name: String) = "src/test/screenshots/backup_${name}_$theme.png"

    @Test
    fun seite() {
        show(BackupState())
        compose.onRoot().captureRoboImage(path("page"))
    }

    @Test
    fun vorschau() {
        show(BackupState(preview = BackupPreview(12, 248, "16. Dezember")))
        compose.onNode(isDialog()).captureRoboImage(path("preview"))
    }

    @Test
    fun fehler() {
        show(BackupState(message = BackupMessage.NEWER_VERSION))
        compose.onRoot().captureRoboImage(path("error"))
    }

    @Test
    fun grosseSchrift() {
        show(BackupState(), fontScale = 2f)
        compose.onRoot().captureRoboImage(path("font200"))
        compose.onNodeWithText("Als CSV speichern").performScrollTo()
        compose.onRoot().captureRoboImage(path("font200_end"))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
