package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import kotlinx.coroutines.flow.Flow

interface PersonRepository {
    /** Personen mit Saldo, nach Namen sortiert. */
    fun observeAll(includeArchived: Boolean = false): Flow<List<PersonBalance>>

    fun observe(id: PersonId): Flow<PersonBalance?>

    suspend fun create(name: String): PersonId

    /**
     * Gleicher Lookup-Key = gleiche Person: Name, Foto und Nummer werden aufgefrischt,
     * eine archivierte Person wird wieder aktiv.
     */
    suspend fun upsertFromContact(contact: DeviceContact): PersonId

    suspend fun update(person: Person)

    /** Löscht die Person samt ihren Buchungen und Daueraufträgen. */
    suspend fun delete(id: PersonId)
}
