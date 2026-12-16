package io.github.benjaminbiber.quitt.core.insights

import java.time.YearMonth

/** Zeitraum der Auswertung in ganzen Monaten, der laufende Monat zählt mit. */
public enum class InsightsPeriod {
    SIX_MONTHS,
    TWELVE_MONTHS,
    THIS_YEAR,
    ;

    /** Alle Monate des Zeitraums, ältester zuerst, [current] als letzter. */
    public fun months(current: YearMonth): List<YearMonth> {
        val count = when (this) {
            SIX_MONTHS -> 6
            TWELVE_MONTHS -> 12
            THIS_YEAR -> current.monthValue
        }
        return List(count) { current.minusMonths((count - 1 - it).toLong()) }
    }
}
