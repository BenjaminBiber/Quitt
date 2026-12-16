package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface EntryRepository {
    /** Neueste zuerst. */
    fun observeForPerson(id: PersonId): Flow<List<Entry>>

    /** Neueste zuerst, beide Grenzen einschließlich. */
    fun observeBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<Entry>>

    suspend fun get(id: EntryId): Entry?

    /** Alle in einer Transaktion. */
    suspend fun add(entries: List<NewEntry>): List<EntryId>

    suspend fun update(entry: Entry)

    /** Rückgabe für „Rückgängig“; `null`, wenn es die Buchung nicht gab. */
    suspend fun delete(id: EntryId): Entry?

    /** Fügt eine gelöschte Buchung mit ihrer alten ID wieder ein. */
    suspend fun restore(entry: Entry)
}
