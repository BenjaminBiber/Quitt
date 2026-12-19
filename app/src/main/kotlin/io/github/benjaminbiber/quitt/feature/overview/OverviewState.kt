package io.github.benjaminbiber.quitt.feature.overview

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import java.time.LocalDate

/** Was die Übersicht zeigt. Während [Loading] bleibt die Seite leer, damit nichts aufblitzt. */
sealed interface OverviewState {
    data object Loading : OverviewState

    /** Noch keine Person angelegt. */
    data object Empty : OverviewState

    /**
     * [incoming] = Summe der positiven Salden, [outgoing] = Betrag der Summe der negativen (nie negativ),
     * [total] = Differenz mit Vorzeichen. [open] ist nach [sort] sortiert, [settled] und [archived] nach Namen.
     * Archivierte zählen in keiner der Summen mit. [loans] ist alles, was noch nicht zurück ist, nach Frist sortiert.
     */
    data class Content(
        val total: Money,
        val incoming: Money,
        val outgoing: Money,
        val open: List<PersonBalance>,
        val settled: List<PersonBalance>,
        val archived: List<PersonBalance>,
        val sort: OverviewSort,
        val today: LocalDate,
        val loans: List<OverviewLoan> = emptyList(),
    ) : OverviewState
}
