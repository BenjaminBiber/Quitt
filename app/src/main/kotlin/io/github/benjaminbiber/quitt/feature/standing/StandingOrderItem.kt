package io.github.benjaminbiber.quitt.feature.standing

import io.github.benjaminbiber.quitt.data.model.StandingOrder
import java.time.LocalDate

/**
 * Zeile der Liste. [date] ist der nächste Termin, bei beendeten Aufträgen der letzte (oder der Start,
 * wenn es nie einen gab). [personName] ist der Vorname.
 */
data class StandingOrderItem(val order: StandingOrder, val personName: String, val date: LocalDate)
