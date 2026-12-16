package io.github.benjaminbiber.quitt.widget

import io.github.benjaminbiber.quitt.core.money.Money

/** Erfundene Stände der Bildvorlage. */
internal object WidgetSamples {
    val mockup = WidgetState.Content(
        total = Money(148_20),
        people = listOf(
            WidgetPerson("Lena Maurer", Money(96_40)),
            WidgetPerson("Jonas Seidl", Money(91_30)),
            WidgetPerson("Tom Kern", Money(-39_50)),
        ),
    )
}
