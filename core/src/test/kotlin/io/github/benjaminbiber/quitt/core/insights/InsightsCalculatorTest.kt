package io.github.benjaminbiber.quitt.core.insights

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertThrows
import org.junit.Test

class InsightsCalculatorTest {
    private val december = YearMonth.of(2026, 12)
    private val november = YearMonth.of(2026, 11)
    private val months = InsightsPeriod.SIX_MONTHS.months(december)

    private fun entry(
        cents: Long,
        category: Category = Category.FOOD,
        date: LocalDate = LocalDate.of(2026, 12, 12),
        kind: EntryKind = EntryKind.EXPENSE,
    ) = InsightsEntry(kind, Money(cents), category, date)

    @Test
    fun `Rückzahlungen zählen nicht als Ausgabe`() {
        val result = InsightsCalculator.calculate(
            listOf(
                entry(50_00),
                entry(-20_00, kind = EntryKind.REPAYMENT),
                // Ich zahle meine eigene Schuld zurück: weder ausgelegt noch zurückbekommen.
                entry(15_00, kind = EntryKind.REPAYMENT),
            ),
            months,
        )

        assertThat(result.spent).isEqualTo(Money.of(50))
        assertThat(result.repaid).isEqualTo(Money.of(20))
        assertThat(result.months.last().spent).isEqualTo(Money.of(50))
        assertThat(result.categories.map { it.spent }.sum()).isEqualTo(Money.of(50))
    }

    @Test
    fun `was andere für mich bezahlt haben, habe ich nicht ausgelegt`() {
        val result = InsightsCalculator.calculate(listOf(entry(-39_50)), months)

        assertThat(result.spent).isEqualTo(Money.ZERO)
        assertThat(result.repaid).isEqualTo(Money.ZERO)
        assertThat(result.categories).isEmpty()
    }

    @Test
    fun `Monate ohne Buchung erscheinen mit 0 Euro`() {
        val result = InsightsCalculator.calculate(
            listOf(entry(10_00), entry(5_00, date = LocalDate.of(2026, 9, 30))),
            months,
        )

        assertThat(result.months.map { it.month.monthValue }).containsExactly(7, 8, 9, 10, 11, 12).inOrder()
        assertThat(result.months.map { it.spent.cents }).containsExactly(0L, 0L, 5_00L, 0L, 0L, 10_00L).inOrder()
    }

    @Test
    fun `Buchungen außerhalb des Zeitraums zählen nicht`() {
        val result = InsightsCalculator.calculate(
            listOf(
                entry(1_00, date = LocalDate.of(2026, 6, 30)),
                entry(2_00, date = LocalDate.of(2026, 7, 1)),
                entry(4_00, date = LocalDate.of(2026, 12, 31)),
                entry(8_00, date = LocalDate.of(2027, 1, 1)),
                entry(-1_00, date = LocalDate.of(2026, 6, 30), kind = EntryKind.REPAYMENT),
            ),
            months,
        )

        assertThat(result.spent).isEqualTo(Money.of(6))
        assertThat(result.repaid).isEqualTo(Money.ZERO)
    }

    @Test
    fun `höchstens sechs Kategorien, der Rest steht als Sonstiges am Ende und die Summe stimmt`() {
        val entries = Category.entries.mapIndexed { index, category -> entry((index + 1) * 10_01L, category) }

        val result = InsightsCalculator.calculate(entries, months)

        // OTHER hat selbst 80,08 €, dazu die beiden kleinsten: FOOD 10,01 € und GROCERIES 20,02 €.
        assertThat(result.categories.map { it.category }).containsExactly(
            Category.GIFT,
            Category.SUBSCRIPTION,
            Category.LEISURE,
            Category.HOME,
            Category.TRAVEL,
            Category.OTHER,
        ).inOrder()
        assertThat(result.categories.last().spent).isEqualTo(Money.of(110, 11))
        assertThat(result.categories.map { it.spent }.sum()).isEqualTo(result.spent)
    }

    @Test
    fun `sieben Kategorien ohne Sonstiges werden ebenfalls zu sechs Zeilen`() {
        val entries = (Category.entries - Category.OTHER).map { entry(10_00, it) }

        val result = InsightsCalculator.calculate(entries, months)

        assertThat(result.categories).hasSize(6)
        assertThat(result.categories.last().category).isEqualTo(Category.OTHER)
        assertThat(result.categories.last().spent).isEqualTo(Money.of(20))
    }

    @Test
    fun `Kategorien stehen absteigend mit gerundetem Anteil`() {
        val result = InsightsCalculator.calculate(
            listOf(entry(1_00, Category.OTHER), entry(1_00, Category.FOOD), entry(4_00, Category.TRAVEL)),
            months,
        )

        assertThat(result.categories).containsExactly(
            CategoryTotal(Category.TRAVEL, Money.of(4), 67),
            CategoryTotal(Category.FOOD, Money.of(1), 17),
            CategoryTotal(Category.OTHER, Money.of(1), 17),
        ).inOrder()
    }

    @Test
    fun `ein gewählter Monat filtert Summe, Rückzahlungen und Kategorien, nicht die Monate`() {
        val entries = listOf(
            entry(10_00),
            entry(-3_00, kind = EntryKind.REPAYMENT),
            entry(7_00, Category.HOME, LocalDate.of(2026, 11, 20)),
        )

        val result = InsightsCalculator.calculate(entries, months, november)

        assertThat(result.spent).isEqualTo(Money.of(7))
        assertThat(result.repaid).isEqualTo(Money.ZERO)
        assertThat(result.categories.map { it.category }).containsExactly(Category.HOME)
        assertThat(result.months).isEqualTo(InsightsCalculator.calculate(entries, months).months)
    }

    @Test
    fun `ein Monat außerhalb des Zeitraums ist ein Fehler`() {
        assertThrows(IllegalArgumentException::class.java) {
            InsightsCalculator.calculate(emptyList(), months, YearMonth.of(2020, 1))
        }
    }

    @Test
    fun `Zeiträume enden mit dem laufenden Monat`() {
        val march = YearMonth.of(2027, 3)

        assertThat(InsightsPeriod.SIX_MONTHS.months(march).first()).isEqualTo(YearMonth.of(2026, 10))
        assertThat(InsightsPeriod.TWELVE_MONTHS.months(march)).hasSize(12)
        assertThat(InsightsPeriod.THIS_YEAR.months(march))
            .containsExactly(YearMonth.of(2027, 1), YearMonth.of(2027, 2), march).inOrder()
    }
}
