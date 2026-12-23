package io.github.benjaminbiber.quitt.feature.settle

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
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

/** „Quitt machen“ und „Quitt!“ als Bild unter `src/test/screenshots/settle_<zustand>_<theme>.png`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w392dp-h844dp-420dpi")
class SettleScreenshotTest(private val theme: String) {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf<SettleState>(SettleState.Loading)

    private fun show(initial: SettleState, fontScale: Float = 1f) {
        state = initial
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = theme == "dark") { SettleContent(state, SettleActions()) }
            }
        }
    }

    private fun capture(name: String) =
        compose.onRoot().captureRoboImage("src/test/screenshots/settle_${name}_$theme.png")

    @Test
    fun alles() {
        show(SettleSamples.input())
        capture("all")
    }

    @Test
    fun teil() {
        show(SettleSamples.input(partial = "20").copy(method = SettleMethod.CASH))
        capture("part")
    }

    @Test
    fun fuerAndere() {
        show(SettleSamples.withOthers(partial = "50"))
        capture("others")
    }

    @Test
    fun blattFuerAndere() = sheet("others_sheet")

    @Test
    fun blattFuerAndereGrosseSchrift() = sheet("others_sheet_font200", fontScale = 2f)

    private fun sheet(name: String, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                QuittTheme(darkTheme = theme == "dark") {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        SettleOthersContent(SettleSamples.withOthers(partial = "50"), SettleActions(), onDone = {})
                    }
                }
            }
        }
        capture(name)
    }

    @Test
    fun zuVielUndGeaendert() {
        show(SettleSamples.input("Tom Kern", -39_50, partial = "50").copy(balanceChanged = true))
        capture("too_much")
    }

    @Test
    fun teilGrosseSchrift() {
        show(SettleSamples.input(partial = "20"), fontScale = 2f)
        capture("part_font200")
    }

    @Test
    fun quitt() {
        show(SettleState.Settled(SettleSamples.input()))
        capture("done")
    }

    @Test
    fun quittGrosseSchrift() {
        show(SettleState.Settled(SettleSamples.input()), fontScale = 2f)
        capture("done_font200")
    }

    @Test
    fun quittWaechst() {
        show(SettleSamples.input())
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread {
            state = SettleState.Settled(SettleSamples.input())
            Snapshot.sendApplyNotifications()
        }
        compose.mainClock.advanceTimeBy(200)
        capture("reveal")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = listOf("dark", "light")
    }
}
