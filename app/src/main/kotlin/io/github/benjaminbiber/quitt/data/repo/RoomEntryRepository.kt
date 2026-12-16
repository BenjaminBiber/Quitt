package io.github.benjaminbiber.quitt.data.repo

import androidx.room.withTransaction
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomEntryRepository(private val database: QuittDatabase, private val clock: Clock) : EntryRepository {
    private val dao = database.entryDao()

    override fun observeForPerson(id: PersonId): Flow<List<Entry>> =
        dao.observeForPerson(id.value).map { rows -> rows.map { it.toModel() } }

    override fun observeBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<Entry>> =
        dao.observeBetween(from.toEpochDay(), toInclusive.toEpochDay()).map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: EntryId): Entry? = dao.getById(id.value)?.toModel()

    override suspend fun add(entries: List<NewEntry>): List<EntryId> {
        val createdAt = clock.instant()
        return dao.insertAll(entries.map { it.toEntity(createdAt) }).map(::EntryId)
    }

    override suspend fun update(entry: Entry) = dao.update(entry.toEntity())

    override suspend fun delete(id: EntryId): Entry? = database.withTransaction {
        val entry = dao.getById(id.value)
        if (entry != null) dao.deleteById(entry.id)
        entry?.toModel()
    }

    override suspend fun restore(entry: Entry) {
        dao.insert(entry.toEntity())
    }
}
