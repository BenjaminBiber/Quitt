package io.github.benjaminbiber.quitt.data.backup

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Buchung in einer Sicherung. [amountCents] trägt das Vorzeichen: positiv = die Person schuldet mir. */
@Serializable
data class BackupEntry(
    val id: Long,
    val personId: Long,
    val kind: EntryKind,
    val amountCents: Long,
    val title: String,
    val category: Category,
    @Serializable(with = LocalDateSerializer::class) val date: LocalDate,
    val split: BackupSplit? = null,
    val standingOrderId: Long? = null,
    @Serializable(with = LocalDateSerializer::class) val occurrenceDate: LocalDate? = null,
    @Serializable(with = InstantSerializer::class) val createdAt: Instant,
    val purchaseId: Long? = null,
)
