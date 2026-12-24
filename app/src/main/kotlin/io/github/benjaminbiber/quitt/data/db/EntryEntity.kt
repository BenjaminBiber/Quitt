package io.github.benjaminbiber.quitt.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind

/**
 * Zeile der Tabelle `entries`. [amountCents] trägt das Vorzeichen: positiv = die Person schuldet mir.
 *
 * Der eindeutige Index über ([standingOrderId], [occurrenceEpochDay]) sorgt dafür, dass ein Termin
 * eines Dauerauftrags höchstens einmal gebucht wird.
 */
@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = StandingOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["standingOrderId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["personId", "dateEpochDay"]),
        Index(value = ["standingOrderId", "occurrenceEpochDay"], unique = true),
        Index(value = ["purchaseId"]),
    ],
)
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val kind: EntryKind,
    val amountCents: Long,
    val title: String,
    val category: Category,
    val dateEpochDay: Long,
    val splitGroupId: String?,
    val splitTotalCents: Long?,
    val splitPartyCount: Int?,
    val standingOrderId: Long?,
    val occurrenceEpochDay: Long?,
    /** Millisekunden seit 1970. */
    val createdAt: Long,
    /** Anschaffung, aus deren Aufteilung die Buchung stammt (seit Version 4). */
    val purchaseId: Long? = null,
)
