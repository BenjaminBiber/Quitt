package io.github.benjaminbiber.quitt.widget

import android.graphics.Canvas
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.glance.appwidget.compose
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.benjaminbiber.quitt.core.money.Money
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Zeichnet das Widget über echte RemoteViews, so wie der Startbildschirm. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-night-420dpi")
class QuittWidgetScreenshotTest {
    /** [shown] ist der Platz auf dem Startbildschirm; er ist meist etwas größer als die gewählte Stufe [size]. */
    private fun capture(name: String, size: DpSize, state: WidgetState = WidgetSamples.mockup, shown: DpSize = size) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val views = runBlocking { QuittWidget { flowOf(state) }.compose(activity, size = size) }
        val density = activity.resources.displayMetrics.density
        val host = FrameLayout(activity)
        host.addView(views.apply(activity, host))
        activity.setContentView(
            host,
            FrameLayout.LayoutParams((shown.width.value * density).toInt(), (shown.height.value * density).toInt()),
        )
        shadowOf(activity.mainLooper).idle()
        // Auf ein leeres Bild gezeichnet bleiben die Ecken durchsichtig, wie für previewImage nötig.
        val bitmap = createBitmap(host.width, host.height)
        host.draw(Canvas(bitmap))
        bitmap.captureRoboImage("src/test/screenshots/widget_$name.png")
    }

    @Test
    fun `2×2 dunkel`() = capture("small_dark", QuittWidget.SMALL)

    @Test
    @Config(qualifiers = "w411dp-h891dp-notnight-420dpi")
    fun `2×2 hell`() = capture("small_light", QuittWidget.SMALL)

    @Test
    fun `2×2 niedrig`() = capture("small_low_dark", QuittWidget.SMALL_LOW)

    @Test
    fun `4×2 dunkel`() = capture("wide_dark", QuittWidget.WIDE)

    @Test
    @Config(qualifiers = "w411dp-h891dp-notnight-420dpi")
    fun `4×2 hell`() = capture("wide_light", QuittWidget.WIDE)

    @Test
    fun `4×2 niedrig`() = capture("wide_low_dark", QuittWidget.WIDE_LOW)

    @Test
    fun `4×2 niedrig mit hohen Beträgen`() = capture(
        "wide_low_large_amounts",
        QuittWidget.WIDE_LOW,
        WidgetState.Content(
            total = Money(-123_456_78),
            people = listOf(
                WidgetPerson("Maximiliane Oberhuber-Seidl", Money(-123_450_00)),
                WidgetPerson("Tom Kern", Money(1_234_56)),
            ),
        ),
    )

    @Test
    fun `auf dem Handy füllen vier Personen den Platz`() =
        capture("phone_dark", QuittWidget.ROOMY, WidgetSamples.many, shown = PHONE)

    @Test
    @Config(qualifiers = "w411dp-h891dp-notnight-420dpi")
    fun `auf dem Handy stehen zwei Personen oben beieinander`() =
        capture("phone_two_light", QuittWidget.ROOMY, WidgetSamples.two, shown = PHONE)

    @Test
    fun `drei Spalten breit passen ebenfalls vier Personen`() =
        capture("phone_narrow_dark", QuittWidget.WIDE_TALL, WidgetSamples.many, shown = DpSize(266.dp, 224.dp))

    @Test
    fun `höher gezogen passen fünf Personen`() =
        capture("phone_tall_dark", QuittWidget.ROOMY_TALL, WidgetSamples.many, shown = DpSize(360.dp, 300.dp))

    @Test
    @Config(fontScale = 2f)
    fun `auf dem Handy mit Schriftgröße 200 Prozent`() =
        capture("phone_font200", QuittWidget.ROOMY, WidgetSamples.many, shown = PHONE)

    @Test
    fun `gesperrt dunkel`() = capture("locked_dark", QuittWidget.SMALL, WidgetState.Locked)

    @Test
    fun `gesperrt niedrig`() = capture("locked_low_dark", QuittWidget.SMALL_LOW, WidgetState.Locked)

    @Test
    @Config(fontScale = 2f)
    fun `2×2 mit Schriftgröße 200 Prozent`() = capture("small_font200", QuittWidget.SMALL)

    @Test
    @Config(fontScale = 2f)
    fun `4×2 mit Schriftgröße 200 Prozent`() = capture("wide_font200", QuittWidget.WIDE)

    @Test
    @Config(fontScale = 2f)
    fun `4×2 niedrig mit Schriftgröße 200 Prozent`() = capture("wide_low_font200", QuittWidget.WIDE_LOW)

    @Test
    @Config(fontScale = 2f)
    fun `gesperrt mit Schriftgröße 200 Prozent`() = capture("locked_font200", QuittWidget.SMALL, WidgetState.Locked)

    private companion object {
        /** Platz eines 4×2 auf einem Pixel 9. */
        val PHONE = DpSize(360.dp, 224.dp)
    }
}
