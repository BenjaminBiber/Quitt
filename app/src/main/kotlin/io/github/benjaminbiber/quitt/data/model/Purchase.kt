package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import java.time.Instant
import java.time.LocalDate

/**
 * Etwas, das ich bezahlt habe und vielleicht erst später auf andere aufteile. Zählt in keinem Saldo mit.
 *
 * [shares] kommt aus den Buchungen, die beim Aufteilen entstanden sind: Verschwindet die letzte davon, ist die
 * Anschaffung von selbst wieder offen.
 */
data class Purchase(
    val id: PurchaseId,
    val amount: Money,
    val title: String,
    val category: Category,
    val date: LocalDate,
    val createdAt: Instant,
    val shares: List<PurchaseShare> = emptyList(),
) {
    val isDistributed: Boolean get() = shares.isNotEmpty()
}
