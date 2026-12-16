package io.github.benjaminbiber.quitt.data.repo

import androidx.room.withTransaction
import io.github.benjaminbiber.quitt.contacts.ContactPhotos
import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.data.db.PersonEntity
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RoomPersonRepository(
    private val database: QuittDatabase,
    private val clock: Clock,
    private val photos: ContactPhotos = ContactPhotos.Uncopied,
) : PersonRepository {
    private val dao = database.personDao()

    /** Sonst könnte das Aufräumen eine Kopie löschen, deren Person noch nicht gespeichert ist. */
    private val photoLock = Mutex()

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

    override suspend fun upsertFromContact(contact: DeviceContact): PersonId = photoLock.withLock {
        val photo = contact.photoUri?.let { photos.keep(it) }
        database.withTransaction {
            val existing = dao.getByLookupKey(contact.lookupKey)
            if (existing != null) {
                dao.update(existing.refreshedFrom(contact, photo).copy(phone = contact.phone, archived = false))
                PersonId(existing.id)
            } else {
                val id = dao.insert(
                    PersonEntity(
                        name = contact.name,
                        contactLookupKey = contact.lookupKey,
                        photoUri = photo,
                        phone = contact.phone,
                        archived = false,
                        createdAt = clock.millis(),
                    ),
                )
                PersonId(id)
            }
        }
    }

    override suspend fun refreshFromContact(contact: DeviceContact): Boolean = photoLock.withLock {
        val photo = contact.photoUri?.let { photos.keep(it) }
        database.withTransaction {
            val existing = dao.getByLookupKey(contact.lookupKey) ?: return@withTransaction false
            val refreshed = existing.refreshedFrom(contact, photo)
            if (refreshed != existing) dao.update(refreshed)
            refreshed != existing
        }
    }

    /**
     * [photo] ist die Kopie des Kontaktfotos. Ließ es sich nicht kopieren, bleibt das bisherige Foto.
     * Stimmen eigener Name und Kontakt überein, folgt die Person wieder dem Kontakt.
     */
    private fun PersonEntity.refreshedFrom(contact: DeviceContact, photo: String?): PersonEntity = copy(
        name = if (nameEdited) name else contact.name,
        nameEdited = nameEdited && name != contact.name,
        photoUri = if (contact.photoUri == null) null else photo ?: photoUri,
    )

    override suspend fun update(person: Person) = dao.update(person.toEntity())

    override suspend fun delete(id: PersonId) {
        dao.deleteById(id.value)
        deleteUnusedPhotos()
    }

    override suspend fun deleteUnusedPhotos() = photoLock.withLock { photos.retainOnly { dao.photoUris() } }
}
