package io.github.benjaminbiber.quitt.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.benjaminbiber.quitt.core.ledger.Category

/** Zeile der Tabelle `purchases` (seit Version 4). Ob sie aufgeteilt ist, sagt [EntryEntity.purchaseId]. */
@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Ohne die Positionen aus [PurchaseItemEntity]. */
    val amountCents: Long,
    val title: String,
    val category: Category,
    val dateEpochDay: Long,
    /** Millisekunden seit 1970. */
    val createdAt: Long,
)
