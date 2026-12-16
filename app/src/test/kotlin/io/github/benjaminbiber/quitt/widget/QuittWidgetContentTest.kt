package io.github.benjaminbiber.quitt.widget

import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.glance.appwidget.testing.unit.GlanceAppWidgetUnitTest
import androidx.glance.appwidget.testing.unit.hasStartActivityClickAction
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasContentDescription
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.MainActivity
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.ui.navigation.DEEP_LINK_NEW_ENTRY
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuittWidgetContentTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun show(size: DpSize, state: WidgetState, check: GlanceAppWidgetUnitTest.() -> Unit) {
        runGlanceAppWidgetUnitTest {
            setContext(context)
            setAppWidgetSize(size)
            provideComposable { QuittWidgetContent(state) }
            check()
        }
    }

    private fun GlanceAppWidgetUnitTest.assertShown(vararg texts: String) =
        texts.forEach { onAllNodes(hasText(it))[0].assertExists() }

    private fun GlanceAppWidgetUnitTest.assertMissing(vararg texts: String) =
        texts.forEach { onNode(hasText(it)).assertDoesNotExist() }

    @Test
    fun `2×2 zeigt Überschrift, Betrag und Plus, aber keine Personen`() =
        show(QuittWidget.SMALL, WidgetSamples.mockup) {
            assertShown("Unterm Strich bekommst du", "148,20")
            onNode(hasContentDescription("Anschreiben")).assertExists()
            assertMissing("Lena", "Jonas", "Tom")
        }

    @Test
    fun `4×2 zeigt dazu drei Personen mit Betrag und Richtung in Worten`() =
        show(QuittWidget.WIDE, WidgetSamples.mockup) {
            assertShown("148,20", "Lena Maurer", "96,40", "Jonas Seidl", "91,30", "Tom Kern", "39,50", "schuldest du")
        }

    @Test
    fun `niedriges 4×2 zeigt nur Personen, die ganz hineinpassen`() = show(QuittWidget.WIDE_LOW, WidgetSamples.mockup) {
        assertShown("Lena Maurer", "Jonas Seidl")
        assertMissing("Tom Kern")
    }

    @Test
    fun `mehr Platz zeigt mehr Personen`() {
        show(QuittWidget.ROOMY, WidgetSamples.many) {
            assertShown("Maximiliane Oberhuber-Seidl", "Lena Maurer", "Jonas Seidl", "Tom Kern")
            assertMissing("Mia")
        }
        show(QuittWidget.ROOMY_TALL, WidgetSamples.many) { assertShown("Maximiliane Oberhuber-Seidl", "Mia") }
    }

    @Test
    fun `jede hohe Stufe passt auch in ein Widget mit drei Spalten`() {
        // Verlangt eine Stufe mehr Breite, nimmt der Startbildschirm die niedrige und zeigt nur zwei Personen.
        assertThat(QuittWidget.WIDE.width).isEqualTo(QuittWidget.WIDE_LOW.width)
        assertThat(QuittWidget.WIDE_TALL.width).isEqualTo(QuittWidget.WIDE_LOW.width)
    }

    @Test
    fun `Schulden und Ausgeglichenes haben eigene Überschriften`() {
        show(QuittWidget.SMALL, WidgetState.Content(Money(-39_50), emptyList())) {
            assertShown("Unterm Strich schuldest du", "39,50")
        }
        show(QuittWidget.WIDE, WidgetState.Content(Money.ZERO, emptyList())) {
            assertShown("Alles im Lot", "0,00", "Nichts offen")
        }
    }

    @Test
    fun `gesperrt stehen weder Namen noch Beträge da`() = QuittWidget.SIZES.forEach { size ->
        show(size, WidgetState.Locked) {
            assertShown("Gesperrt, zum Öffnen antippen")
            assertMissing("€", "Lena", "bekommst", "schuldest")
            onNode(hasContentDescription("Anschreiben")).assertDoesNotExist()
            onNode(hasStartActivityClickAction(WidgetIntents.overview(context))).assertExists()
        }
    }

    @Test
    fun `Antippen öffnet die Übersicht, das Plus den Editor`() = show(QuittWidget.WIDE, WidgetSamples.mockup) {
        val overview = WidgetIntents.overview(context)
        val editor = WidgetIntents.newEntry(context)

        onNode(hasStartActivityClickAction(overview)).assertExists()
        onNode(hasStartActivityClickAction(editor)).assertExists()
        assertThat(overview.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(overview.data).isNull()
        assertThat(editor.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(editor.dataString).isEqualTo(DEEP_LINK_NEW_ENTRY)
    }
}
