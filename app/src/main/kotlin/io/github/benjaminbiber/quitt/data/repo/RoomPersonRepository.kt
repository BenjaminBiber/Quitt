package io.github.benjaminbiber.quitt.data.repo

import androidx.room.withTransaction
import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.data.db.PersonEntity
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomPersonRepository(private val database: QuittDatabase, private val clock: Clock) : PersonRepository {
    private val dao = database.personDao()

    override fun observeAll(includeArchived: Boolean): Flow<List<PersonBalance>> =
        dao.observeBalances(includeArchived).map { rows -> rows.map { it.toModel() } }

    override fun observe(id: PersonId): Flow<PersonBalance?> = dao.observeBalance(id.value).map { it?.toModel() }

    override suspend fun create(name: String): PersonId = PersonId(
        dao.insert(
            PersonEntity(
                name = name,
                contactLookupKey = null,
                photoUri = null,
                phone = null,
                archived = false,
                createdAt = clock.millis(),
            ),
        ),
    )

    override suspend fun upsertFromContact(contact: DeviceContact): PersonId = database.withTransaction {
        val existing = dao.getByLookupKey(contact.lookupKey)
        if (existing != null) {
            dao.update(
                existing.copy(
                    name = contact.name,
                    photoUri = contact.photoUri,
                    phone = contact.phone,
                    archived = false,
                ),
            )
            PersonId(existing.id)
        } else {
            val id = dao.insert(
                PersonEntity(
                    name = contact.name,
                    contactLookupKey = contact.lookupKey,
                    photoUri = contact.photoUri,
                    phone = contact.phone,
                    archived = false,
                    createdAt = clock.millis(),
                ),
            )
            PersonId(id)
        }
    }

    override suspend fun update(person: Person) = dao.update(person.toEntity())

    override suspend fun delete(id: PersonId) = dao.deleteById(id.value)
}
