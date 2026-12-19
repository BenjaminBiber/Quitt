package io.github.benjaminbiber.quitt.core.loan

import java.time.LocalDate

/**
 * Wie lange etwas weg sein darf: ohne Frist, eine feste Frist ab dem Tag des Verleihens oder bis zu einem Tag.
 * Eine feste Frist wandert mit, wenn sich der Tag des Verleihens ändert; ein gewählter Tag bleibt stehen.
 */
public sealed interface LoanTerm {
    /** Rückgabetag bei Verleihen am [lentOn], `null` ohne Frist. */
    public fun dueDate(lentOn: LocalDate): LocalDate?

    public data object Open : LoanTerm {
        override fun dueDate(lentOn: LocalDate): LocalDate? = null
    }

    public data class For(val period: LoanPeriod) : LoanTerm {
        override fun dueDate(lentOn: LocalDate): LocalDate = period.dueDate(lentOn)
    }

    public data class Until(val date: LocalDate) : LoanTerm {
        override fun dueDate(lentOn: LocalDate): LocalDate = date
    }

    public companion object {
        /** Zum Ändern einer gespeicherten Leihe: Passt [due] zu einer festen Frist ab [lentOn], gilt diese. */
        public fun of(lentOn: LocalDate, due: LocalDate?): LoanTerm {
            if (due == null) return Open
            val period = LoanPeriod.entries.firstOrNull { it.dueDate(lentOn) == due }
            return if (period != null) For(period) else Until(due)
        }
    }
}
