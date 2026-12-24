package io.github.benjaminbiber.quitt.data.backup

import io.github.benjaminbiber.quitt.core.ledger.Category
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Anschaffung in einer Sicherung (seit Version 3). Aufgeteilt ist sie, wenn eine [BackupEntry] auf sie verweist. */
@Serializable
data class BackupPurchase(
    val id: Long,
    val amountCents: Long,
    val title: String,
    val category: Category,
    @Serializable(with = LocalDateSerializer::class) val date: LocalDate,
    @Serializable(with = InstantSerializer::class) val createdAt: Instant,
    val items: List<BackupPurchaseItem> = emptyList(),
)
