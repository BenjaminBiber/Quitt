package io.github.benjaminbiber.quitt.contacts

import android.util.Log
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Frischt Name und Foto verknüpfter Personen aus dem Adressbuch auf. Nur mit Berechtigung;
 * fehlt ein Kontakt, bleibt die Person unverändert. Löscht nie eine Person, nur Fotos, die niemand mehr braucht.
 */
class ContactSync @Inject constructor(private val contacts: ContactsSource, private val persons: PersonRepository) {
    /** Beim App-Start in [scope] (nie auf dem Haupt-Thread). Ein Fehler im Adressbuch beendet die App nicht. */
    fun onAppStart(scope: CoroutineScope): Job = scope.launch {
        try {
            refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Kontakte beim Start nicht aufgefrischt", e)
        }
    }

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

    private companion object {
        const val TAG = "ContactSync"
    }
}
