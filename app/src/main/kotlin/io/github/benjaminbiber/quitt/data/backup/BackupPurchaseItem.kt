package io.github.benjaminbiber.quitt.data.backup

import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Position einer [BackupPurchase]. */
@Serializable
data class BackupPurchaseItem(
    val id: Long,
    val amountCents: Long,
    val title: String,
    @Serializable(with = LocalDateSerializer::class) val date: LocalDate,
    @Serializable(with = InstantSerializer::class) val createdAt: Instant,
)
