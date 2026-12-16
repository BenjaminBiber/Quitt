package io.github.benjaminbiber.quitt.core.recurrence

import io.github.benjaminbiber.quitt.core.money.Money
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

public data class Recurrence(
    val start: LocalDate,
    val frequency: Frequency,
    val interval: Int = 1,
    val end: RecurrenceEnd = RecurrenceEnd.Never,
) {
    init {
        require(interval >= 1) { "Intervall muss mindestens 1 sein: $interval" }
    }

    /** Immer von [start] aus gerechnet (start.plusMonths(n * interval)), nie vom vorigen Termin. */
    public fun occurrences(): Sequence<LocalDate> {
        val all = generateSequence(0L) { it + 1 }.map(::nth)
        return when (end) {
            RecurrenceEnd.Never -> all
            is RecurrenceEnd.On -> all.takeWhile { it <= end.date }
            is RecurrenceEnd.After -> all.take(end.count)
        }
    }

    public fun dueBetween(afterExclusive: LocalDate?, untilInclusive: LocalDate): List<LocalDate> = occurrences()
        .takeWhile { it <= untilInclusive }
        .filter { afterExclusive == null || it > afterExclusive }
        .toList()

    public fun nextAfter(date: LocalDate): LocalDate? = occurrences().firstOrNull { it > date }

    /** Umgerechnet auf einen Monat, für „kommt jeden Monat von selbst dazu“. */
    public fun monthlyAmount(amount: Money): Money {
        val (perYear, divisor) = when (frequency) {
            Frequency.WEEKLY -> 52L to 12L * interval
            Frequency.MONTHLY -> 1L to interval.toLong()
            Frequency.YEARLY -> 1L to 12L * interval
        }
        val result = BigDecimal.valueOf(amount.cents)
            .multiply(BigDecimal.valueOf(perYear))
            .divide(BigDecimal.valueOf(divisor), 0, RoundingMode.HALF_UP)
        return Money(result.longValueExact())
    }

    private fun nth(n: Long): LocalDate {
        val step = n * interval
        return when (frequency) {
            Frequency.WEEKLY -> start.plusWeeks(step)
            Frequency.MONTHLY -> start.plusMonths(step)
            Frequency.YEARLY -> start.plusYears(step)
        }
    }
}
