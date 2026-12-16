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
     * eine archivierte Person wird wieder aktiv. Ein selbst vergebener Name bleibt.
     */
    suspend fun upsertFromContact(contact: DeviceContact): PersonId

    /**
     * Frischt Name und Foto der verknüpften Person auf; ein selbst vergebener Name bleibt.
     * `true`, wenn sich etwas geändert hat.
     */
    suspend fun refreshFromContact(contact: DeviceContact): Boolean

    suspend fun update(person: Person)

    /** Löscht die Person samt ihren Buchungen, Daueraufträgen und der Kopie ihres Fotos. */
    suspend fun delete(id: PersonId)

    /** Löscht Fotokopien, die zu keiner Person mehr gehören. */
    suspend fun deleteUnusedPhotos()
}
