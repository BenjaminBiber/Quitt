package io.github.benjaminbiber.quitt.feature.picker

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.benjaminbiber.quitt.contacts.ContactsSource
import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.core.search.matchesSearch
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Sucht in Personen aus Quitt und Kontakten, sammelt die Auswahl und legt beim Übernehmen Personen an.
 * Das Ergebnis erscheint einmal in [finished]; der Bildschirm reicht es an den Navigator weiter.
 */
@HiltViewModel
class PersonPickerViewModel @Inject constructor(
    private val persons: PersonRepository,
    private val contacts: ContactsSource,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val selected = MutableStateFlow<List<PickerItem>>(emptyList())
    private val deviceContacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    private val finishedIds = MutableStateFlow<List<PersonId>?>(null)
    private var busy = false

    val finished: StateFlow<List<PersonId>?> = finishedIds.asStateFlow()

    val state: StateFlow<PersonPickerUiState> =
        combine(persons.observeAll(), deviceContacts, query, selected, ::pickerState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MILLIS), PersonPickerUiState())

    /** Nach erteilter Berechtigung aufrufen; ohne Berechtigung bleibt die Liste der Kontakte leer. */
    fun loadContacts() {
        viewModelScope.launch { deviceContacts.value = contacts.all() }
    }

    fun onQueryChange(text: String) {
        query.value = text
    }

    /** Bei [multiple] an- oder abwählen, sonst sofort übernehmen. Wer dazukommt, leert die Suche für den Nächsten. */
    fun onItemClick(item: PickerItem, multiple: Boolean) {
        if (!multiple) {
            finish(listOf(item))
            return
        }
        if (selected.value.any { it.key == item.key }) {
            selected.update { current -> current.filterNot { it.key == item.key } }
        } else {
            select(item)
        }
    }

    fun confirm() {
        if (selected.value.isNotEmpty()) finish(selected.value)
    }

    /** Person nur mit Namen. Bei [multiple] landet sie in der Auswahl, sonst schließt der Picker. */
    fun createNamed(name: String, multiple: Boolean) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = persons.create(trimmed)
            addOrFinish(PickerItem.Existing(id, trimmed, photoUri = null, phone = null), multiple)
        }
    }

    /** Ergebnis der Systemauswahl; `null`, wenn abgebrochen. */
    fun onSystemPick(uri: Uri?, multiple: Boolean) {
        if (uri == null) return
        viewModelScope.launch {
            val contact = contacts.fromPickResult(uri) ?: return@launch
            val id = persons.upsertFromContact(contact)
            addOrFinish(PickerItem.Existing(id, contact.name, contact.photoUri, contact.phone), multiple)
        }
    }

    private fun addOrFinish(item: PickerItem.Existing, multiple: Boolean) {
        if (multiple) {
            select(item)
        } else {
            finishedIds.value = listOf(item.id)
        }
    }

    private fun select(item: PickerItem) {
        selected.update { current -> if (current.any { it.key == item.key }) current else current + item }
        query.value = ""
    }

    private fun finish(items: List<PickerItem>) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            val ids = items.map { item ->
                when (item) {
                    is PickerItem.Existing -> item.id
                    is PickerItem.Contact -> persons.upsertFromContact(item.contact)
                }
            }
            finishedIds.value = ids.distinct()
        }
    }

    private companion object {
        const val STOP_MILLIS = 5_000L
    }
}

private const val RECENT_COUNT = 5

internal fun pickerState(
    persons: List<PersonBalance>,
    contacts: List<DeviceContact>,
    query: String,
    selected: List<PickerItem>,
): PersonPickerUiState {
    val linkedKeys = persons.mapNotNull { it.person.contactLookupKey }.toSet()
    val personItems = persons.map {
        PickerItem.Existing(it.person.id, it.person.name, it.person.photoUri, it.person.phone)
    }
    val contactItems = contacts.filter { it.lookupKey !in linkedKeys }.map(PickerItem::Contact)
    val searching = query.isNotBlank()
    val recentIds = if (searching) {
        emptySet()
    } else {
        persons.filter { it.lastEntryDate != null }
            .sortedByDescending { it.lastEntryDate }
            .take(RECENT_COUNT)
            .map { it.person.id }
    }
    val recent = recentIds.map { id -> personItems.first { it.id == id } }
    val rest = (personItems.filter { it.id !in recentIds } + contactItems)
        .filter { matchesSearch(query, it.name, it.phone) }
    return PersonPickerUiState(
        query = query,
        recent = recent,
        items = rest,
        selected = selected,
        createName = query.trim().takeIf { searching && rest.isEmpty() },
    )
}
