package io.github.benjaminbiber.quitt.core.split

import io.github.benjaminbiber.quitt.core.money.Money

/** Wie ein Gesamtbetrag auf die Beteiligten verteilt wird. */
public sealed interface Split {
    public data object Equal : Split

    /** Je Beteiligtem >= 0, Summe > 0. */
    public data class Shares(val shares: List<Int>) : Split

    /** Summe muss dem Gesamtbetrag entsprechen. */
    public data class Exact(val amounts: List<Money>) : Split
}
