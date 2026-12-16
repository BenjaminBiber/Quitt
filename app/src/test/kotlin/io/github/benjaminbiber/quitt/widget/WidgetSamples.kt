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

    /** So viele, dass auch ein hohes Widget voll wird, mit langen und kurzen Namen. */
    val many = WidgetState.Content(
        total = Money(301_70),
        people = listOf(
            WidgetPerson("Maximiliane Oberhuber-Seidl", Money(120_00)),
            WidgetPerson("Lena Maurer", Money(96_40)),
            WidgetPerson("Jonas Seidl", Money(91_30)),
            WidgetPerson("Tom Kern", Money(-39_50)),
            WidgetPerson("Mia", Money(33_50)),
        ),
    )

    val two = WidgetState.Content(total = Money(187_70), people = mockup.people.take(2))
}
