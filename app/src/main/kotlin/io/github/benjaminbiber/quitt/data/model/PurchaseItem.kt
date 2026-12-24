package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.money.Money
import java.time.Instant
import java.time.LocalDate

/** Einzelne Ausgabe innerhalb einer Anschaffung, etwa „Käse“ beim Raclette-Abend. */
data class PurchaseItem(
    val id: PurchaseItemId,
    val amount: Money,
    val title: String,
    val date: LocalDate,
    val createdAt: Instant,
)
