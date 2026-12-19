package io.github.benjaminbiber.quitt.core.loan

import java.time.LocalDate

/** Feste Leihfristen zum Antippen. Gespeichert wird nur der Tag, der daraus folgt. */
public enum class LoanPeriod {
    ONE_WEEK,
    TWO_WEEKS,
    ONE_MONTH,
    THREE_MONTHS,
    ;

    /** Rückgabetag bei Verleihen am [lentOn]. Gibt es den Tag im Zielmonat nicht, gilt dessen letzter. */
    public fun dueDate(lentOn: LocalDate): LocalDate = when (this) {
        ONE_WEEK -> lentOn.plusWeeks(1)
        TWO_WEEKS -> lentOn.plusWeeks(2)
        ONE_MONTH -> lentOn.plusMonths(1)
        THREE_MONTHS -> lentOn.plusMonths(3)
    }
}
