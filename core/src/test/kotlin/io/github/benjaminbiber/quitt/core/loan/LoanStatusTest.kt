package io.github.benjaminbiber.quitt.core.loan

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Test

class LoanStatusTest {
    private val today = LocalDate.of(2026, 12, 16)

    @Test
    fun `ohne Frist bleibt es offen, egal wie lange`() {
        assertThat(LoanStatus.of(due = null, returnedOn = null, today = today)).isEqualTo(LoanStatus.NoTerm)
    }

    @Test
    fun `vor, am und nach dem Rückgabetag`() {
        assertThat(LoanStatus.of(today.plusDays(1), null, today)).isEqualTo(LoanStatus.DueIn(1))
        assertThat(LoanStatus.of(today.plusDays(14), null, today)).isEqualTo(LoanStatus.DueIn(14))
        assertThat(LoanStatus.of(today, null, today)).isEqualTo(LoanStatus.DueToday)
        assertThat(LoanStatus.of(today.minusDays(1), null, today)).isEqualTo(LoanStatus.Overdue(1))
        assertThat(LoanStatus.of(today.minusDays(40), null, today)).isEqualTo(LoanStatus.Overdue(40))
    }

    @Test
    fun `zurück ist zurück, auch nach dem Rückgabetag`() {
        val back = today.minusDays(2)

        assertThat(LoanStatus.of(today.minusDays(10), back, today)).isEqualTo(LoanStatus.Returned(back))
        assertThat(LoanStatus.of(null, back, today)).isEqualTo(LoanStatus.Returned(back))
    }
}
