package io.github.benjaminbiber.quitt.core.loan

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Wo eine Leihe heute steht, gemessen an Rückgabetag und Rückgabe. */
public sealed interface LoanStatus {
    /** Noch weg, ohne Frist. */
    public data object NoTerm : LoanStatus

    /** Noch weg, zurück in [days] Tagen (mindestens 1). */
    public data class DueIn(val days: Int) : LoanStatus

    /** Noch weg, heute ist der Rückgabetag. */
    public data object DueToday : LoanStatus

    /** Noch weg, der Rückgabetag ist [days] Tage her (mindestens 1). */
    public data class Overdue(val days: Int) : LoanStatus

    /** Zurück seit [on]. */
    public data class Returned(val on: LocalDate) : LoanStatus

    public companion object {
        public fun of(due: LocalDate?, returnedOn: LocalDate?, today: LocalDate): LoanStatus {
            if (returnedOn != null) return Returned(returnedOn)
            if (due == null) return NoTerm
            val days = ChronoUnit.DAYS.between(today, due).toInt()
            return when {
                days > 0 -> DueIn(days)
                days == 0 -> DueToday
                else -> Overdue(-days)
            }
        }
    }
}
