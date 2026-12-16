package io.github.benjaminbiber.quitt.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** Verbindet das Widget mit dem Startbildschirm. */
class QuittWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuittWidget()
}
