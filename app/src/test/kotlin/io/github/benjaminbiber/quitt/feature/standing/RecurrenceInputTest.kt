package io.github.benjaminbiber.quitt.feature.standing

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import java.time.LocalDate
import org.junit.Test

class RecurrenceInputTest {
    private val today = LocalDate.of(2026, 12, 16)

    @Test
    fun `Vorschau für den 31 springt in kurzen Monaten auf den Letzten und zurück`() {
        val input = RecurrenceInput(start = LocalDate.of(2027, 1, 31))

        assertThat(input.upcoming(today)).containsExactly(
            LocalDate.of(2027, 1, 31),
            LocalDate.of(2027, 2, 28),
            LocalDate.of(2027, 3, 31),
        ).inOrder()
    }

    @Test
    fun `Start in der Vergangenheit zählt die Termine vor heute`() {
        val input = RecurrenceInput(start = LocalDate.of(2026, 9, 16))

        assertThat(input.pastDue(today)).isEqualTo(3)
        // Der heutige Termin ist kein vergangener, er steht zuerst in der Vorschau.
        assertThat(input.upcoming(today).first()).isEqualTo(today)
    }

    @Test
    fun `schon Erledigtes zählt weder als vergangen noch als nächster Termin`() {
        val input = RecurrenceInput(start = LocalDate.of(2026, 9, 16))
        val processed = LocalDate.of(2026, 12, 16)

        assertThat(input.pastDue(today, after = processed)).isEqualTo(0)
        assertThat(input.upcoming(today, after = processed).first()).isEqualTo(LocalDate.of(2027, 1, 16))
    }

    @Test
    fun `alle zwei Wochen mit Ende nach drei Mal`() {
        val input = RecurrenceInput(
            start = today,
            frequency = Frequency.WEEKLY,
            interval = 2,
            end = RecurrenceEndKind.AFTER,
            endCount = 3,
        )

        assertThat(input.upcoming(today, count = 5)).containsExactly(
            today,
            today.plusWeeks(2),
            today.plusWeeks(4),
        ).inOrder()
    }

    @Test
    fun `Ende vor dem Start ergibt keinen Rhythmus`() {
        val input = RecurrenceInput(start = today, end = RecurrenceEndKind.ON, endDate = today.minusDays(1))

        assertThat(input.recurrence).isNull()
        assertThat(input.upcoming(today)).isEmpty()
        assertThat(input.pastDue(today)).isEqualTo(0)
    }

    @Test
    fun `Abstand und Anzahl bleiben in ihren Grenzen`() {
        val input = RecurrenceInput(start = today)

        assertThat(input.withInterval(0).interval).isEqualTo(1)
        assertThat(input.withInterval(99).interval).isEqualTo(RecurrenceInput.MAX_INTERVAL)
        assertThat(input.withEndCount(0).endCount).isEqualTo(1)
    }

    @Test
    fun `aus einem gespeicherten Rhythmus und zurück`() {
        val stored = Recurrence(today, Frequency.YEARLY, 2, RecurrenceEnd.On(LocalDate.of(2030, 1, 1)))

        assertThat(RecurrenceInput.of(stored).recurrence).isEqualTo(stored)
        val after = Recurrence(today, Frequency.MONTHLY, end = RecurrenceEnd.After(4))
        assertThat(RecurrenceInput.of(after).recurrence).isEqualTo(after)
    }
}
