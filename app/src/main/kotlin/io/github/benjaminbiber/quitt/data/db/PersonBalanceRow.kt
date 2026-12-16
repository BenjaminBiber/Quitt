package io.github.benjaminbiber.quitt.data.db

import androidx.room.Embedded

/** Ergebnis der Saldo-Abfrage: Person mit Summe, Anzahl und letzter Buchung. */
data class PersonBalanceRow(
    @Embedded val person: PersonEntity,
    val balanceCents: Long,
    val entryCount: Int,
    val lastEntryTitle: String?,
    val lastEntryEpochDay: Long?,
)
