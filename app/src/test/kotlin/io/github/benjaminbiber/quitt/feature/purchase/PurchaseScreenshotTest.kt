package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.data.model.Purchase
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Reiter „Anschaffungen“ und Editor als Bild, dunkel und hell, unter `src/test/screenshots/purchase_…`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class PurchaseScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private fun capture(
        name: String,
        fontScale: Float = 1f,
        prepare: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = theme == "dark", content = content)
            }
        }
        prepare()
        compose.onRoot().captureRoboImage("src/test/screenshots/purchase_${name}_$theme.png")
    }

    private fun list(name: String, state: PurchasesState, fontScale: Float = 1f, prepare: () -> Unit = {}) =
        capture(name, fontScale, prepare) {
            PurchasesContent(state, onAdd = {}, onOpen = {}, onDistribute = {})
        }

    private fun editor(name: String, state: PurchaseEditorState, fontScale: Float = 1f) =
        capture(name, fontScale) { PurchaseEditorContent(state, PurchaseEditorActions()) }

    @Test
    fun liste() = list("list", PurchaseSamples.list) { compose.onNodeWithText("Aufgeteilt (2)").performClick() }

    @Test
    fun leer() = list("empty", PurchasesState.Empty)

    @Test
    fun listeGrosseSchrift() = list("list_font200", PurchaseSamples.list, fontScale = 2f)

    @Test
    fun editorNeu() = editor("editor_new", PurchaseSamples.fresh)

    @Test
    fun editorOffen() = editor("editor_open", PurchaseSamples.open)

    @Test
    fun editorAufgeteilt() = editor("editor_distributed", PurchaseSamples.distributed)

    @Test
    fun editorGrosseSchrift() = editor("editor_font200", PurchaseSamples.distributed, fontScale = 2f)

    private fun detail(name: String, purchase: Purchase, fontScale: Float = 1f) = capture(name, fontScale) {
        PurchaseDetailContent(PurchaseSamples.detail(purchase), PurchaseDetailActions())
    }

    @Test
    fun seiteMitPositionen() = detail("detail", PurchaseSamples.collecting)

    @Test
    fun seiteMitPositionenGrosseSchrift() = detail("detail_font200", PurchaseSamples.collecting, fontScale = 2f)

    @Test
    fun seiteOhnePositionen() = detail("detail_empty", PurchaseSamples.empty)

    @Test
    fun seiteAufgeteilt() = detail(
        "detail_distributed",
        PurchaseSamples.collecting.copy(shares = PurchaseSamples.raclette.shares),
    )

    @Test
    fun position() = capture("item_editor") {
        PurchaseItemEditorContent(PurchaseSamples.itemEditing, PurchaseItemEditorActions())
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
