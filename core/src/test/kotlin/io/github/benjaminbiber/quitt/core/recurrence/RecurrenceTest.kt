package io.github.benjaminbiber.quitt.core.recurrence

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import java.time.LocalDate
import org.junit.Assert.assertThrows
import org.junit.Test

class RecurrenceTest {
    private fun date(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d)

    @Test
    fun `monatlich ab dem 31 Januar haelt den Monatsletzten`() {
        val r = Recurrence(date(2027, 1, 31), Frequency.MONTHLY)
        assertThat(r.occurrences().take(4).toList()).containsExactly(
            date(2027, 1, 31),
            date(2027, 2, 28),
            date(2027, 3, 31),
            date(2027, 4, 30),
        ).inOrder()
    }

    @Test
    fun `jaehrlich ab dem 29 Februar`() {
        val r = Recurrence(date(2028, 2, 29), Frequency.YEARLY)
        assertThat(r.occurrences().take(5).toList()).containsExactly(
            date(2028, 2, 29),
            date(2029, 2, 28),
            date(2030, 2, 28),
            date(2031, 2, 28),
            date(2032, 2, 29),
        ).inOrder()
    }

    @Test
    fun `alle zwei Wochen mit drei Terminen`() {
        val r = Recurrence(date(2027, 1, 1), Frequency.WEEKLY, 2, RecurrenceEnd.After(3))
        assertThat(r.occurrences().toList())
            .containsExactly(date(2027, 1, 1), date(2027, 1, 15), date(2027, 1, 29)).inOrder()
    }

    @Test
    fun `Ende an einem Tag zaehlt mit`() {
        val r = Recurrence(date(2027, 1, 1), Frequency.MONTHLY, end = RecurrenceEnd.On(date(2027, 3, 1)))
        assertThat(r.occurrences().toList()).hasSize(3)
        assertThat(r.nextAfter(date(2027, 3, 1))).isNull()
    }

    @Test
    fun `faellige Termine ohne Wassermarke beginnen beim Start`() {
        val r = Recurrence(date(2027, 1, 10), Frequency.MONTHLY)
        assertThat(r.dueBetween(null, date(2027, 3, 9)))
            .containsExactly(date(2027, 1, 10), date(2027, 2, 10)).inOrder()
        assertThat(r.dueBetween(date(2027, 1, 10), date(2027, 3, 10)))
            .containsExactly(date(2027, 2, 10), date(2027, 3, 10)).inOrder()
        assertThat(r.dueBetween(null, date(2027, 1, 9))).isEmpty()
    }

    @Test
    fun `naechster Termin nach einem Tag`() {
        val r = Recurrence(date(2027, 1, 10), Frequency.WEEKLY)
        assertThat(r.nextAfter(date(2027, 1, 10))).isEqualTo(date(2027, 1, 17))
        assertThat(r.nextAfter(date(2026, 1, 1))).isEqualTo(date(2027, 1, 10))
    }

    @Test
    fun `Monatsbetrag kaufmaennisch gerundet`() {
        val start = date(2027, 1, 1)
        assertThat(Recurrence(start, Frequency.YEARLY).monthlyAmount(Money(6000))).isEqualTo(Money(500))
        assertThat(Recurrence(start, Frequency.WEEKLY).monthlyAmount(Money(1000))).isEqualTo(Money(4333))
        assertThat(Recurrence(start, Frequency.MONTHLY, 2).monthlyAmount(Money(1001))).isEqualTo(Money(501))
    }

    @Test
    fun `ungueltige Regeln werfen`() {
        assertThrows(IllegalArgumentException::class.java) { Recurrence(date(2027, 1, 1), Frequency.WEEKLY, 0) }
        assertThrows(IllegalArgumentException::class.java) {
            Recurrence(date(2027, 1, 1), Frequency.WEEKLY, end = RecurrenceEnd.After(0))
        }
    }
}
