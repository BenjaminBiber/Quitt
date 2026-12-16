package io.github.benjaminbiber.quitt.core.insights

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum
import java.time.YearMonth

/** Rechnet aus Buchungen aus, wann und wofür ich etwas ausgelegt habe (FR-21). */
public object InsightsCalculator {
    /** Mehr Zeilen zeigt die Auswertung nicht, „Sonstiges“ eingeschlossen. */
    public const val MAX_CATEGORIES: Int = 6

    /**
     * Ausgelegt sind nur Ausgaben, die ich bezahlt habe (Betrag > 0). Als zurück gelten nur Rückzahlungen an
     * mich (Betrag < 0), nicht die, mit denen ich meine eigenen Schulden begleiche. Buchungen außerhalb von
     * [months] zählen nicht; [selected] schränkt alles außer den Monatssummen auf einen Monat ein.
     */
    public fun calculate(
        entries: List<InsightsEntry>,
        months: List<YearMonth>,
        selected: YearMonth? = null,
    ): Insights {
        require(selected == null || selected in months) { "$selected liegt nicht im Zeitraum" }
        val byMonth = entries.groupBy { YearMonth.from(it.date) }
        val inScope = (if (selected == null) months else listOf(selected)).flatMap { byMonth[it].orEmpty() }
        val expenses = inScope.filter { it.isSpent }
        return Insights(
            spent = expenses.map { it.amount }.sum(),
            repaid = -inScope.filter { it.kind == EntryKind.REPAYMENT && it.amount.isNegative }.map { it.amount }.sum(),
            months = months.map { month ->
                MonthTotal(month, byMonth[month].orEmpty().filter { it.isSpent }.map { it.amount }.sum())
            },
            categories = categories(expenses),
        )
    }

    private val InsightsEntry.isSpent: Boolean get() = kind == EntryKind.EXPENSE && amount.isPositive

    private fun categories(expenses: List<InsightsEntry>): List<CategoryTotal> {
        val total = expenses.map { it.amount }.sum()
        val sums = expenses
            .groupBy { it.category }
            .map { (category, items) -> category to items.map { it.amount }.sum() }
            .sortedWith(compareByDescending<Pair<Category, Money>> { it.second }.thenBy { it.first })
        return limit(sums).map { (category, spent) -> CategoryTotal(category, spent, percent(spent, total)) }
    }

    /** Bei zu vielen Kategorien gehen die kleinsten in „Sonstiges“ auf, das dann als Rest am Ende steht. */
    private fun limit(sums: List<Pair<Category, Money>>): List<Pair<Category, Money>> {
        if (sums.size <= MAX_CATEGORIES) return sums
        val top = sums.filter { it.first != Category.OTHER }.take(MAX_CATEGORIES - 1)
        val rest = (sums - top.toSet()).map { it.second }.sum()
        return top + (Category.OTHER to rest)
    }

    private fun percent(part: Money, total: Money): Int =
        ((Math.multiplyExact(part.cents, 200L) + total.cents) / Math.multiplyExact(total.cents, 2L)).toInt()
}
