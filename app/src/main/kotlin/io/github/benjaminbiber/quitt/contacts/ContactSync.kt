package io.github.benjaminbiber.quitt.contacts

import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Frischt Name und Foto verknüpfter Personen aus dem Adressbuch auf. Nur mit Berechtigung;
 * fehlt ein Kontakt, bleibt die Person unverändert. Löscht nie etwas.
 */
class ContactSync @Inject constructor(private val contacts: ContactsSource, private val persons: PersonRepository) {
    /** Anzahl der geänderten Personen. */
    suspend fun refresh(): Int {
        if (!contacts.hasPermission()) return 0
        val linked = persons.observeAll(includeArchived = true).first()
            .map { it.person }
            .filter { it.contactLookupKey != null }
        if (linked.isEmpty()) return 0
        val found = contacts.byLookupKeys(linked.mapNotNull { it.contactLookupKey })
        var changed = 0
        for (person in linked) {
            val contact = found[person.contactLookupKey] ?: continue
            if (contact.name != person.name || contact.photoUri != person.photoUri) {
                persons.update(person.copy(name = contact.name, photoUri = contact.photoUri))
                changed++
            }
        }
        return changed
    }
}
