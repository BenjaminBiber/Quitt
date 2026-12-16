package io.github.benjaminbiber.quitt.feature.standing

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.standing.PendingOccurrence
import java.time.LocalDate

/** Was der Reiter „Daueraufträge“ zeigt. Während [Loading] bleibt die Seite leer, damit nichts aufblitzt. */
sealed interface StandingOrdersState {
    data object Loading : StandingOrdersState

    /** Noch kein Dauerauftrag angelegt. */
    data object Empty : StandingOrdersState

    /**
     * [monthly] = Summe der laufenden automatischen Aufträge, auf einen Monat umgerechnet, mit Vorzeichen.
     * [automatic] und [ask] sind nach dem nächsten Termin sortiert, [paused] und [ended] ebenso.
     */
    data class Content(
        val monthly: Money,
        val pending: List<PendingOccurrence>,
        val automatic: List<StandingOrderItem>,
        val ask: List<StandingOrderItem>,
        val paused: List<StandingOrderItem>,
        val ended: List<StandingOrderItem>,
        val today: LocalDate,
    ) : StandingOrdersState
}
