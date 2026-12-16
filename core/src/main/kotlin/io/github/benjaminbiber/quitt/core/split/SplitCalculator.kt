package io.github.benjaminbiber.quitt.core.split

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum

public object SplitCalculator {
    /** Teile in der Reihenfolge der Beteiligten. Summe == total. Restcents gehen von vorn verteilt
     *  an die größten Reste. Ungültige Eingaben: IllegalArgumentException. */
    public fun split(total: Money, partyCount: Int, split: Split): List<Money> {
        require(total.isPositive) { "Gesamtbetrag muss positiv sein: $total" }
        require(partyCount >= 1) { "Mindestens ein Beteiligter nötig: $partyCount" }
        return when (split) {
            Split.Equal -> byShares(total, List(partyCount) { 1 })
            is Split.Shares -> {
                require(split.shares.size == partyCount) { "Anzahl der Anteile passt nicht" }
                require(split.shares.all { it >= 0 } && split.shares.sum() > 0) { "Anteile ungültig" }
                byShares(total, split.shares)
            }
            is Split.Exact -> {
                require(split.amounts.size == partyCount) { "Anzahl der Beträge passt nicht" }
                require(split.amounts.sum() == total) { "Summe der Beträge ungleich $total" }
                split.amounts
            }
        }
    }

    private fun byShares(total: Money, shares: List<Int>): List<Money> {
        val shareSum = shares.sumOf { it.toLong() }
        val products = shares.map { Math.multiplyExact(total.cents, it.toLong()) }
        val floors = products.map { it / shareSum }.toMutableList()
        val remainders = products.map { it % shareSum }
        val leftover = (total.cents - floors.sum()).toInt()
        // Stabil sortiert: bei gleichem Rest kommt der vordere zuerst.
        remainders.indices.sortedByDescending { remainders[it] }.take(leftover).forEach { floors[it]++ }
        return floors.map(::Money)
    }
}
