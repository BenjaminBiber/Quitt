package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Hält den [EntryDraft], sichert ihn bei jeder Eingabe im [SavedStateHandle] und speichert genau einmal.
 * Mit [entryId] wird eine bestehende Buchung geändert, sonst ist die übergebene Person vorausgewählt.
 */
class EntryEditorViewModel(
    persons: PersonRepository,
    private val entries: EntryRepository,
    private val orders: StandingOrderRepository,
    private val processor: StandingOrderProcessor,
    clock: Clock,
    private val savedState: SavedStateHandle,
    personId: PersonId?,
    private val entryId: EntryId?,
    private val categoryName: (Category) -> String,
) : ViewModel() {
    /** Compose-Zustand statt Flow: Textfelder brauchen ihre Eingabe im selben Frame zurück. */
    var state: EntryEditorState by mutableStateOf(initialState(LocalDate.now(clock), personId))
        private set

    init {
        viewModelScope.launch {
            persons.observeAll(includeArchived = true).collect { state = state.copy(people = it) }
        }
        if (entryId != null) viewModelScope.launch { load(entryId) }
    }

    /** Ohne Wirkung, solange geladen oder schon gespeichert wird. */
    fun change(transform: EntryDraft.() -> EntryDraft) {
        if (state.status != EditorStatus.READY) return
        state = state.copy(draft = state.draft.transform())
        savedState[DRAFT_KEY] = encode(state.draft)
        savedState[BASELINE_KEY] = encode(state.baseline)
    }

    /** Doppeltes Antippen speichert nur einmal: Danach ist der Zustand nicht mehr `READY`. */
    fun save() {
        if (!state.canSave) return
        val draft = state.draft
        state = state.copy(status = EditorStatus.SAVING)
        viewModelScope.launch {
            val saved = if (entryId == null && draft.repeat != null) {
                // Nur Daueraufträge: Die erste Buchung legt der Processor an, sonst stünde sie doppelt da.
                draft.toStandingOrders(categoryName).forEach { orders.add(it) }
                processor.run()
                true
            } else if (entryId == null) {
                entries.add(draft.toEntries(UUID.randomUUID().toString(), categoryName)).isNotEmpty()
            } else {
                val current = entries.get(entryId)
                if (current != null) entries.update(draft.applyTo(current, categoryName))
                current != null
            }
            state = state.copy(status = if (saved) EditorStatus.SAVED else EditorStatus.MISSING)
        }
    }

    private suspend fun load(id: EntryId) {
        val entry = entries.get(id)
        state = if (entry == null) {
            state.copy(status = EditorStatus.MISSING)
        } else {
            val loaded = EntryDraft.of(entry, categoryName)
            state.copy(
                entry = entry,
                draft = restored(DRAFT_KEY) ?: loaded,
                baseline = restored(BASELINE_KEY) ?: loaded,
                status = EditorStatus.READY,
            )
        }
    }

    private fun initialState(today: LocalDate, personId: PersonId?): EntryEditorState {
        val fresh = EntryDraft(date = today, persons = listOfNotNull(personId))
        return EntryEditorState(
            draft = restored(DRAFT_KEY) ?: fresh,
            baseline = restored(BASELINE_KEY) ?: fresh,
            today = today,
            editing = entryId != null,
            status = if (entryId == null) EditorStatus.READY else EditorStatus.LOADING,
        )
    }

    private fun restored(key: String): EntryDraft? =
        savedState.get<String>(key)?.let { Json.decodeFromString<SavedEntryDraft>(it).toDraft() }

    private fun encode(draft: EntryDraft): String = Json.encodeToString(SavedEntryDraft.of(draft))

    private companion object {
        const val DRAFT_KEY = "entry.draft"
        const val BASELINE_KEY = "entry.baseline"
    }
}
