package io.github.benjaminbiber.quitt.feature.loan

/** Warum sich eine Leihe noch nicht speichern lässt. */
enum class LoanProblem {
    NO_PERSON,

    /** Weder Titel noch Foto: Es bliebe offen, worum es geht. */
    NO_THING,

    /** Der Rückgabetag liegt vor dem Tag des Verleihens. */
    DUE_BEFORE_LENT,
}
