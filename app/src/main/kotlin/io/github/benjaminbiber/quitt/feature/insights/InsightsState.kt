package io.github.benjaminbiber.quitt.feature.insights

import io.github.benjaminbiber.quitt.core.insights.Insights
import io.github.benjaminbiber.quitt.core.insights.InsightsPeriod
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import java.time.LocalDate
import java.time.YearMonth

/** Was die Auswertung zeigt. Während [Loading] bleibt die Seite leer, damit nichts aufblitzt. */
sealed interface InsightsState {
    data object Loading : InsightsState

    /** Noch gar nichts angeschrieben. */
    data object Empty : InsightsState

    /** [selectedMonth] null = ganzer Zeitraum. [open] sind die größten offenen Salden, unabhängig vom Zeitraum. */
    data class Content(
        val period: InsightsPeriod,
        val selectedMonth: YearMonth?,
        val insights: Insights,
        val open: List<PersonBalance>,
        val today: LocalDate,
    ) : InsightsState
}
