package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence

/** Dauerauftrag vor dem Speichern, ohne id, paused, processedUntil und createdAt. */
data class NewStandingOrder(
    val personId: PersonId,
    val amount: Money,
    val title: String,
    val category: Category,
    val recurrence: Recurrence,
    val mode: BookingMode,
)
