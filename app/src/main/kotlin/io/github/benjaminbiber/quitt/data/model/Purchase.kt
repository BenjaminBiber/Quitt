package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum
import java.time.Instant
import java.time.LocalDate

/**
 * Etwas, das ich bezahlt habe und vielleicht erst später auf andere aufteile. Zählt in keinem Saldo mit.
 *
 * Sie kostet, was direkt an ihr steht ([ownAmount], darf null sein), und dazu alle [items], älteste zuerst.
 * [shares] kommt aus den Buchungen, die beim Aufteilen entstanden sind: Verschwindet die letzte davon, ist die
 * Anschaffung von selbst wieder offen.
 */
data class Purchase(
    val id: PurchaseId,
    val ownAmount: Money,
    val title: String,
    val category: Category,
    val date: LocalDate,
    val createdAt: Instant,
    val shares: List<PurchaseShare> = emptyList(),
    val items: List<PurchaseItem> = emptyList(),
) {
    val amount: Money get() = ownAmount + items.map { it.amount }.sum()

    /** Zeilen, aus denen sich [amount] zusammensetzt. */
    val positionCount: Int get() = items.size + if (ownAmount.isPositive) 1 else 0

    val isDistributed: Boolean get() = shares.isNotEmpty()

    /** Ohne Betrag gibt es noch nichts aufzuteilen. */
    val canDistribute: Boolean get() = !isDistributed && amount.isPositive
}
