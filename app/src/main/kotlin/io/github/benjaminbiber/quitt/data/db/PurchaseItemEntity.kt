package io.github.benjaminbiber.quitt.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Zeile der Tabelle `purchase_items` (seit Version 5), verschwindet mit ihrer Anschaffung. */
@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("purchaseId")],
)
data class PurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseId: Long,
    val amountCents: Long,
    val title: String,
    val dateEpochDay: Long,
    /** Millisekunden seit 1970. */
    val createdAt: Long,
)
