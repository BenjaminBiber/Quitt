package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.standing.StandingOrderNotifier
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * Hält den [StandingOrderDraft] und speichert genau einmal (FR-30, FR-31, FR-33). Mit [orderId] wird ein
 * bestehender Auftrag geändert, pausiert, fortgesetzt oder gelöscht, sonst ist [personId] vorausgewählt.
 * Nach jedem Speichern läuft der [StandingOrderProcessor], damit fällige Termine sofort gebucht sind.
 */
class StandingOrderEditorViewModel(
    persons: PersonRepository,
    private val orders: StandingOrderRepository,
    private val processor: StandingOrderProcessor,
    private val notifier: StandingOrderNotifier,
    private val clock: Clock,
    private val orderId: StandingOrderId?,
    personId: PersonId?,
    private val categoryName: (Category) -> String,
) : ViewModel() {
    /** Compose-Zustand statt Flow: Textfelder brauchen ihre Eingabe im selben Frame zurück. */
    var state: StandingOrderEditorState by mutableStateOf(initialState(LocalDate.now(clock), personId))
        private set

    init {
        viewModelScope.launch {
            persons.observeAll(includeArchived = true).collect { all ->
                state =
                    state.copy(people = all.map { it.person })
            }
        }
        if (orderId != null) viewModelScope.launch { load(orderId) }
    }

    /** Ohne Wirkung, solange geladen oder schon gespeichert wird. */
    fun change(transform: StandingOrderDraft.() -> StandingOrderDraft) {
        if (state.status != StandingEditorStatus.READY) return
        state = state.copy(draft = state.draft.transform())
    }

    /** Doppeltes Antippen speichert nur einmal: Danach ist der Zustand nicht mehr `READY`. */
    fun save() {
        if (!state.canSave) return
        val draft = state.draft
        state = state.copy(status = StandingEditorStatus.SAVING)
        viewModelScope.launch {
            val saved = if (orderId == null) {
                orders.add(draft.toNew(categoryName))
                true
            } else {
                val current = orders.get(orderId)
                if (current != null) orders.update(draft.applyTo(current, categoryName))
                current != null
            }
            if (saved) notifier.show(processor.run())
            state = state.copy(status = if (saved) StandingEditorStatus.SAVED else StandingEditorStatus.MISSING)
        }
    }

    /** Pausieren; eine offene Nachfrage verschwindet. */
    fun pause() = whileEditing { id ->
        orders.pause(id)
        notifier.cancel(id)
    }

    /** Fortsetzen: Termine aus der Pause verfallen, ein heutiger wird gleich fällig. */
    fun resume() = whileEditing { id ->
        orders.resume(id, LocalDate.now(clock))
        notifier.show(processor.run())
    }

    /** Schon gebuchte Einträge bleiben erhalten. */
    fun delete() {
        val id = orderId ?: return
        if (state.status != StandingEditorStatus.READY) return
        state = state.copy(status = StandingEditorStatus.SAVING)
        viewModelScope.launch {
            orders.delete(id)
            notifier.cancel(id)
            state = state.copy(status = StandingEditorStatus.DELETED)
        }
    }

    private fun whileEditing(action: suspend (StandingOrderId) -> Unit) {
        val id = orderId ?: return
        if (state.status != StandingEditorStatus.READY) return
        viewModelScope.launch {
            action(id)
            state = state.copy(order = orders.get(id) ?: state.order)
        }
    }

    private suspend fun load(id: StandingOrderId) {
        val order = orders.get(id)
        state = if (order == null) {
            state.copy(status = StandingEditorStatus.MISSING)
        } else {
            val draft = StandingOrderDraft.of(order, categoryName)
            state.copy(order = order, draft = draft, baseline = draft, status = StandingEditorStatus.READY)
        }
    }

    private fun initialState(today: LocalDate, personId: PersonId?): StandingOrderEditorState {
        val fresh = StandingOrderDraft(recurrence = RecurrenceInput(start = today), personId = personId)
        return StandingOrderEditorState(
            draft = fresh,
            today = today,
            editing = orderId != null,
            status = if (orderId == null) StandingEditorStatus.READY else StandingEditorStatus.LOADING,
        )
    }
}
