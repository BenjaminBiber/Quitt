package io.github.benjaminbiber.quitt.core.recurrence

import java.time.LocalDate

/** Wann eine Wiederholung endet. */
public sealed interface RecurrenceEnd {
    public data object Never : RecurrenceEnd

    /** Letzter möglicher Termin, einschließlich. */
    public data class On(val date: LocalDate) : RecurrenceEnd

    /** Anzahl der Termine, mindestens 1. */
    public data class After(val count: Int) : RecurrenceEnd {
        init {
            require(count >= 1) { "Mindestens ein Termin: $count" }
        }
    }
}
