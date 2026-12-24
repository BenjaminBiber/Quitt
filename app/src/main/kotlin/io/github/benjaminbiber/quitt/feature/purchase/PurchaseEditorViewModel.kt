package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Hält den [PurchaseDraft], sichert ihn bei jeder Eingabe im [SavedStateHandle] und speichert genau einmal. Mit
 * [purchaseId] wird eine bestehende Anschaffung geändert oder gelöscht.
 */
class PurchaseEditorViewModel(
    private val purchases: PurchaseRepository,
    clock: Clock,
    private val savedState: SavedStateHandle,
    private val purchaseId: PurchaseId?,
    private val categoryName: (Category) -> String,
) : ViewModel() {
    /** Compose-Zustand statt Flow: Textfelder brauchen ihre Eingabe im selben Frame zurück. */
    var state: PurchaseEditorState by mutableStateOf(initialState(LocalDate.now(clock)))
        private set

    init {
        if (purchaseId != null) viewModelScope.launch { load(purchaseId) }
    }

    /** Ohne Wirkung, solange geladen oder schon gespeichert wird. */
    fun change(transform: PurchaseDraft.() -> PurchaseDraft) {
        if (state.status != PurchaseEditorStatus.READY) return
        state = state.copy(draft = state.draft.transform())
        savedState[DRAFT_KEY] = encode(state.draft)
        savedState[BASELINE_KEY] = encode(state.baseline)
    }

    /** Doppeltes Antippen speichert nur einmal: Danach ist der Zustand nicht mehr `READY`. */
    fun save() {
        if (!state.canSave) return
        val draft = state.draft
        state = state.copy(status = PurchaseEditorStatus.SAVING)
        viewModelScope.launch {
            val saved = if (purchaseId == null) {
                purchases.add(draft.toNew(categoryName))
                true
            } else {
                val current = purchases.get(purchaseId)
                if (current != null) purchases.update(draft.applyTo(current, categoryName))
                current != null
            }
            state = state.copy(status = if (saved) PurchaseEditorStatus.SAVED else PurchaseEditorStatus.MISSING)
        }
    }

    /** Ohne Rückgängig; Buchungen aus dem Aufteilen bleiben. */
    fun delete() {
        val id = purchaseId ?: return
        if (state.status != PurchaseEditorStatus.READY) return
        state = state.copy(status = PurchaseEditorStatus.SAVING)
        viewModelScope.launch {
            purchases.delete(id)
            state = state.copy(status = PurchaseEditorStatus.DELETED)
        }
    }

    private suspend fun load(id: PurchaseId) {
        val purchase = purchases.get(id)
        state = if (purchase == null) {
            state.copy(status = PurchaseEditorStatus.MISSING)
        } else {
            val loaded = PurchaseDraft.of(purchase, categoryName)
            state.copy(
                purchase = purchase,
                draft = restored(DRAFT_KEY) ?: loaded,
                baseline = restored(BASELINE_KEY) ?: loaded,
                status = PurchaseEditorStatus.READY,
            )
        }
    }

    private fun initialState(today: LocalDate): PurchaseEditorState {
        val fresh = PurchaseDraft(date = today)
        return PurchaseEditorState(
            draft = restored(DRAFT_KEY) ?: fresh,
            baseline = restored(BASELINE_KEY) ?: fresh,
            today = today,
            editing = purchaseId != null,
            status = if (purchaseId == null) PurchaseEditorStatus.READY else PurchaseEditorStatus.LOADING,
        )
    }

    private fun restored(key: String): PurchaseDraft? =
        savedState.get<String>(key)?.let { Json.decodeFromString<SavedPurchaseDraft>(it).toDraft() }

    private fun encode(draft: PurchaseDraft): String = Json.encodeToString(SavedPurchaseDraft.of(draft))

    private companion object {
        const val DRAFT_KEY = "purchase.draft"
        const val BASELINE_KEY = "purchase.baseline"
    }
}
