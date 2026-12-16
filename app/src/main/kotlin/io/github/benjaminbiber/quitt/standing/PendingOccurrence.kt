package io.github.benjaminbiber.quitt.standing

import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import java.time.LocalDate

/** Ältester offener Termin eines Auftrags im Modus „vorher fragen“; [moreWaiting] Termine warten dahinter. */
data class PendingOccurrence(val order: StandingOrder, val person: Person, val date: LocalDate, val moreWaiting: Int)
