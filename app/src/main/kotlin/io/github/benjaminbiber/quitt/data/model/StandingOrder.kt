package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import java.time.Instant
import java.time.LocalDate

data class StandingOrder(
    val id: StandingOrderId,
    val personId: PersonId,
    val amount: Money,
    val title: String,
    val category: Category,
    val recurrence: Recurrence,
    val mode: BookingMode,
    val paused: Boolean,
    val processedUntil: LocalDate?,
    val createdAt: Instant,
)
