package io.github.benjaminbiber.quitt.core.loan

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Test

class LoanTermTest {
    private val lentOn = LocalDate.of(2026, 12, 16)

    @Test
    fun `feste Fristen zählen ab dem Tag des Verleihens`() {
        assertThat(LoanPeriod.entries.map { it.dueDate(lentOn) }).containsExactly(
            LocalDate.of(2026, 12, 23),
            LocalDate.of(2026, 12, 30),
            LocalDate.of(2027, 1, 16),
            LocalDate.of(2027, 3, 16),
        ).inOrder()
    }

    @Test
    fun `einen Monat nach dem 31 Januar ist der letzte Februar`() {
        assertThat(LoanPeriod.ONE_MONTH.dueDate(LocalDate.of(2027, 1, 31))).isEqualTo(LocalDate.of(2027, 2, 28))
        assertThat(LoanPeriod.ONE_MONTH.dueDate(LocalDate.of(2028, 1, 31))).isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test
    fun `eine feste Frist wandert mit dem Tag des Verleihens, ein gewählter Tag bleibt`() {
        val later = lentOn.plusDays(3)
        val fixed = LocalDate.of(2027, 1, 5)

        assertThat(LoanTerm.For(LoanPeriod.ONE_WEEK).dueDate(later)).isEqualTo(LocalDate.of(2026, 12, 26))
        assertThat(LoanTerm.Until(fixed).dueDate(later)).isEqualTo(fixed)
        assertThat(LoanTerm.Open.dueDate(later)).isNull()
    }

    @Test
    fun `gespeicherte Rückgabetage werden wieder zur passenden Frist`() {
        assertThat(LoanTerm.of(lentOn, null)).isEqualTo(LoanTerm.Open)
        assertThat(LoanTerm.of(lentOn, LocalDate.of(2026, 12, 30))).isEqualTo(LoanTerm.For(LoanPeriod.TWO_WEEKS))
        assertThat(LoanTerm.of(lentOn, LocalDate.of(2027, 3, 16))).isEqualTo(LoanTerm.For(LoanPeriod.THREE_MONTHS))
        assertThat(LoanTerm.of(lentOn, LocalDate.of(2027, 1, 5))).isEqualTo(LoanTerm.Until(LocalDate.of(2027, 1, 5)))
    }

    @Test
    fun `jede Frist ergibt nach dem Speichern wieder sich selbst`() {
        val terms = LoanPeriod.entries.map(LoanTerm::For) + LoanTerm.Open + LoanTerm.Until(LocalDate.of(2027, 2, 2))
        terms.forEach { term -> assertThat(LoanTerm.of(lentOn, term.dueDate(lentOn))).isEqualTo(term) }
    }

    @Test
    fun `Namen der Richtungen bleiben stabil`() {
        assertThat(LoanDirection.entries.map { it.name }).containsExactly("LENT", "BORROWED").inOrder()
    }
}
