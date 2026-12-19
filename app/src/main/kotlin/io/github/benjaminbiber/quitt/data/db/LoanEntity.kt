package io.github.benjaminbiber.quitt.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.benjaminbiber.quitt.core.loan.LoanDirection

/**
 * Zeile der Tabelle `loans` (seit Version 3): etwas Verliehenes oder Geliehenes. [title] und [reason] sind leer,
 * wenn nichts eingegeben ist; [photoUri] zeigt auf eine Kopie unter `files/loan-photos`.
 */
@Entity(
    tableName = "loans",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["personId"]), Index(value = ["returnedEpochDay"])],
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val direction: LoanDirection,
    val title: String,
    val reason: String,
    val photoUri: String?,
    val lentEpochDay: Long,
    val dueEpochDay: Long?,
    val returnedEpochDay: Long?,
    /** Millisekunden seit 1970. */
    val createdAt: Long,
)
