package io.github.benjaminbiber.quitt.feature.standing

import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import java.time.LocalDate

/**
 * Eingabe im [RecurrencePicker]. Hält Enddatum und Anzahl auch, solange sie nicht gewählt sind, damit ein
 * Wechsel zwischen „Nie“, „Am …“ und „Nach … Mal“ nichts verliert.
 */
data class RecurrenceInput(
    val start: LocalDate,
    val frequency: Frequency = Frequency.MONTHLY,
    val interval: Int = 1,
    val end: RecurrenceEndKind = RecurrenceEndKind.NEVER,
    val endDate: LocalDate = start.plusYears(1),
    val endCount: Int = DEFAULT_COUNT,
) {
    /** `null`, wenn das Ende vor dem Start liegt und es deshalb keinen Termin gäbe. */
    val recurrence: Recurrence?
        get() = when (end) {
            RecurrenceEndKind.NEVER -> Recurrence(start, frequency, interval)
            RecurrenceEndKind.ON ->
                if (endDate < start) null else Recurrence(start, frequency, interval, RecurrenceEnd.On(endDate))
            RecurrenceEndKind.AFTER -> Recurrence(start, frequency, interval, RecurrenceEnd.After(endCount))
        }

    /** Die nächsten [count] Termine ab [today], die nach [after] liegen (schon Erledigtes zählt nicht). */
    fun upcoming(today: LocalDate, after: LocalDate? = null, count: Int = PREVIEW_COUNT): List<LocalDate> =
        recurrence?.occurrences()
            ?.filter { it >= today && (after == null || it > after) }
            ?.take(count)
            ?.toList()
            .orEmpty()

    /** Termine vor [today], die noch nicht erledigt sind und deshalb gleich nach dem Speichern fällig werden. */
    fun pastDue(today: LocalDate, after: LocalDate? = null): Int =
        recurrence?.dueBetween(after, today.minusDays(1))?.size ?: 0

    fun withInterval(value: Int): RecurrenceInput = copy(interval = value.coerceIn(1, MAX_INTERVAL))

    fun withEndCount(value: Int): RecurrenceInput = copy(endCount = value.coerceIn(1, MAX_COUNT))

    companion object {
        const val MAX_INTERVAL = 12
        const val MAX_COUNT = 999
        const val PREVIEW_COUNT = 3
        private const val DEFAULT_COUNT = 12

        fun of(recurrence: Recurrence): RecurrenceInput {
            val base = RecurrenceInput(recurrence.start, recurrence.frequency, recurrence.interval)
            return when (val end = recurrence.end) {
                RecurrenceEnd.Never -> base
                is RecurrenceEnd.On -> base.copy(end = RecurrenceEndKind.ON, endDate = end.date)
                is RecurrenceEnd.After -> base.copy(end = RecurrenceEndKind.AFTER, endCount = end.count)
            }
        }
    }
}
