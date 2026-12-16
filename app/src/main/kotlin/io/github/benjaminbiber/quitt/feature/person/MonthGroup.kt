package io.github.benjaminbiber.quitt.feature.person

import io.github.benjaminbiber.quitt.data.model.Entry
import java.time.YearMonth

/** Buchungen eines Monats, neueste zuerst. */
data class MonthGroup(val month: YearMonth, val entries: List<Entry>) {
    companion object {
        /** Gruppiert nach Monat; Monate und Buchungen nach Datum absteigend, am selben Tag die zuletzt angelegte zuerst. */
        fun of(entries: List<Entry>): List<MonthGroup> = entries
            .sortedWith(
                compareByDescending<Entry> {
                    it.date
                }.thenByDescending { it.createdAt }.thenByDescending { it.id.value },
            )
            .groupBy { YearMonth.from(it.date) }
            .map { (month, list) -> MonthGroup(month, list) }
    }
}
