package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.money.Money
import java.time.Instant
import java.time.LocalDate

data class Entry(
    val id: EntryId,
    val personId: PersonId,
    val kind: EntryKind,
    val amount: Money,
    val title: String,
    val category: Category,
    val date: LocalDate,
    val split: SplitInfo?,
    val standingOrderId: StandingOrderId?,
    val occurrenceDate: LocalDate?,
    val createdAt: Instant,
    /** Anschaffung, aus deren Aufteilung die Buchung stammt. */
    val purchaseId: PurchaseId? = null,
)
