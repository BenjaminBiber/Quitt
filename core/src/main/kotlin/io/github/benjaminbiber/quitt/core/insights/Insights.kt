package io.github.benjaminbiber.quitt.core.insights

import io.github.benjaminbiber.quitt.core.money.Money

/**
 * Ergebnis der Auswertung. [months] umfasst immer den ganzen Zeitraum; [spent], [repaid] und [categories]
 * gelten für den gewählten Monat, ohne Auswahl ebenfalls für den ganzen Zeitraum.
 */
public data class Insights(
    /** Summe dessen, was ich für andere ausgelegt habe. */
    val spent: Money,
    /** Was andere mir zurückgezahlt haben, nie negativ. */
    val repaid: Money,
    val months: List<MonthTotal>,
    /** Absteigend nach Betrag, ohne leere Kategorien; die Beträge ergeben zusammen [spent]. */
    val categories: List<CategoryTotal>,
)
