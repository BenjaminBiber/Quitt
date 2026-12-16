package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.core.money.Money

/** Warum sich ein [EntryDraft] noch nicht speichern lässt. */
sealed interface EntryProblem {
    data object NoPerson : EntryProblem

    data object NoAmount : EntryProblem

    /** Feste Beträge passen nicht: positiv = noch zu verteilen, negativ = zu viel. */
    data class Unbalanced(val rest: Money) : EntryProblem

    /** Alle Anteile stehen auf null. */
    data object NoShares : EntryProblem

    /** Der ganze Betrag bleibt bei dem, der bezahlt hat. */
    data object NobodyOwes : EntryProblem

    /** Das Ende der Wiederholung liegt vor dem Datum der Buchung. */
    data object RepeatEndsBeforeStart : EntryProblem
}
