package io.github.benjaminbiber.quitt.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.data.model.BookingMode

/** Zeile der Tabelle `standing_orders`. [processedUntilEpochDay] ist die Wassermarke der erledigten Termine. */
@Entity(
    tableName = "standing_orders",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["personId"])],
)
data class StandingOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val amountCents: Long,
    val title: String,
    val category: Category,
    val frequency: Frequency,
    val interval: Int,
    val startEpochDay: Long,
    val endKind: RecurrenceEndKind,
    val endEpochDay: Long?,
    val endCount: Int?,
    val mode: BookingMode,
    val paused: Boolean,
    val processedUntilEpochDay: Long?,
    /** Millisekunden seit 1970. */
    val createdAt: Long,
)
