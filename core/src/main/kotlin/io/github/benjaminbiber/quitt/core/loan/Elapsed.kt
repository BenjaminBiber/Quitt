package io.github.benjaminbiber.quitt.core.loan

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Grob gerundete Zeitspanne für „seit 3 Wochen“: so genau wie nötig, so knapp wie möglich. */
public data class Elapsed(val count: Int, val scale: Scale) {
    public enum class Scale { DAYS, WEEKS, MONTHS, YEARS }

    public companion object {
        private const val DAYS_PER_WEEK = 7
        private const val DAYS_AS_DAYS = 14
        private const val DAYS_AS_WEEKS = 60

        /**
         * Von [from] bis [to], immer abgerundet: unter 14 Tagen in Tagen, unter 60 in Wochen, unter einem Jahr in
         * Monaten, danach in Jahren. Liegt [from] nach [to], sind es 0 Tage.
         */
        public fun between(from: LocalDate, to: LocalDate): Elapsed {
            val days = ChronoUnit.DAYS.between(from, to).toInt()
            val years = ChronoUnit.YEARS.between(from, to).toInt()
            return when {
                days <= 0 -> Elapsed(0, Scale.DAYS)
                days < DAYS_AS_DAYS -> Elapsed(days, Scale.DAYS)
                days < DAYS_AS_WEEKS -> Elapsed(days / DAYS_PER_WEEK, Scale.WEEKS)
                years < 1 -> Elapsed(ChronoUnit.MONTHS.between(from, to).toInt(), Scale.MONTHS)
                else -> Elapsed(years, Scale.YEARS)
            }
        }
    }
}
