package io.github.benjaminbiber.quitt.contacts

import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Frischt Name und Foto verknüpfter Personen aus dem Adressbuch auf. Nur mit Berechtigung;
 * fehlt ein Kontakt, bleibt die Person unverändert. Löscht nie eine Person, nur Fotos, die niemand mehr braucht.
 */
class ContactSync @Inject constructor(private val contacts: ContactsSource, private val persons: PersonRepository) {
    /** Anzahl der geänderten Personen. */
    suspend fun refresh(): Int {
        val changed = if (contacts.hasPermission()) refreshLinked() else 0
        persons.deleteUnusedPhotos()
        return changed
    }

    private suspend fun refreshLinked(): Int {
        val keys = persons.observeAll(includeArchived = true).first().mapNotNull { it.person.contactLookupKey }
        if (keys.isEmpty()) return 0
        return contacts.byLookupKeys(keys).values.count { persons.refreshFromContact(it) }
    }
}
