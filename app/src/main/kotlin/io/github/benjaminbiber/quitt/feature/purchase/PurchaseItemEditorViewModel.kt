package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Position zu [purchaseId] hinzufügen, mit [itemId] eine bestehende ändern oder löschen. Ohne Titel heißt sie
 * [fallbackTitle]. Der Entwurf übersteht im [SavedStateHandle] den Prozesstod.
 */
class PurchaseItemEditorViewModel(
    private val purchases: PurchaseRepository,
    clock: Clock,
    private val savedState: SavedStateHandle,
    private val purchaseId: PurchaseId,
    private val itemId: PurchaseItemId?,
    private val fallbackTitle: String,
) : ViewModel() {
    /** Compose-Zustand statt Flow: Textfelder brauchen ihre Eingabe im selben Frame zurück. */
    var state: PurchaseItemEditorState by mutableStateOf(
        LocalDate.now(clock).let { today ->
            PurchaseItemEditorState(
                draft = PurchaseDraft(date = today),
                today = today,
                editing = itemId != null,
                status = PurchaseEditorStatus.LOADING,
            )
        },
    )
        private set

    init {
        viewModelScope.launch { load() }
    }

    /** Ohne Wirkung, solange geladen oder schon gespeichert wird. */
    fun change(transform: PurchaseDraft.() -> PurchaseDraft) {
        if (state.status != PurchaseEditorStatus.READY) return
        state = state.copy(draft = state.draft.transform())
        savedState[DRAFT_KEY] = Json.encodeToString(SavedPurchaseDraft.of(state.draft))
    }

    /** Doppeltes Antippen speichert nur einmal: Danach ist der Zustand nicht mehr `READY`. */
    fun save() {
        if (!state.canSave) return
        val item = state.draft.toItem(fallbackTitle)
        finish(PurchaseEditorStatus.SAVED) {
            if (itemId == null) purchases.addItem(purchaseId, item) else purchases.updateItem(itemId, item)
        }
    }

    fun delete() {
        if (itemId == null || state.status != PurchaseEditorStatus.READY) return
        finish(PurchaseEditorStatus.DELETED) { purchases.deleteItem(itemId) }
    }

    private fun finish(success: PurchaseEditorStatus, write: suspend () -> Boolean) {
        state = state.copy(status = PurchaseEditorStatus.SAVING)
        viewModelScope.launch {
            val done = write()
            state = state.copy(status = if (done) success else PurchaseEditorStatus.MISSING)
        }
    }

    private suspend fun load() {
        val purchase = purchases.get(purchaseId)?.takeUnless { it.isDistributed }
        val item = purchase?.items?.find { it.id == itemId }
        state = if (purchase == null || (itemId != null && item == null)) {
            state.copy(status = PurchaseEditorStatus.MISSING)
        } else {
            val loaded = if (item == null) state.draft else PurchaseDraft.of(item, fallbackTitle)
            state.copy(
                draft = restored() ?: loaded,
                baseline = loaded,
                purchaseTitle = purchase.title,
                status = PurchaseEditorStatus.READY,
            )
        }
    }

    private fun restored(): PurchaseDraft? =
        savedState.get<String>(DRAFT_KEY)?.let { Json.decodeFromString<SavedPurchaseDraft>(it).toDraft() }

    private companion object {
        const val DRAFT_KEY = "purchaseItem.draft"
    }
}
