package io.github.benjaminbiber.quitt.widget

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.glance.appwidget.compose
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuittWidgetTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun texts(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    @Test
    fun `holt seinen Stand über Hilt aus der echten App`() {
        val views = runBlocking { QuittWidget().compose(context, size = QuittWidget.WIDE) }

        assertThat(texts(views.apply(context, FrameLayout(context)))).containsAtLeast("Alles im Lot", "Nichts offen")
    }
}
