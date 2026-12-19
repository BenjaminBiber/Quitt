package io.github.benjaminbiber.quitt.feature.loan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.LoanRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.loan.LoanPhotos
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Hält den [LoanDraft], sichert ihn bei jeder Eingabe im [SavedStateHandle] und speichert genau einmal. Mit [loanId]
 * wird eine bestehende Leihe geändert, als zurück markiert oder gelöscht, sonst ist [personId] vorausgewählt.
 */
class LoanEditorViewModel(
    persons: PersonRepository,
    private val loans: LoanRepository,
    private val photos: LoanPhotos,
    private val clock: Clock,
    private val savedState: SavedStateHandle,
    personId: PersonId?,
    private val loanId: LoanId?,
) : ViewModel() {
    /** Compose-Zustand statt Flow: Textfelder brauchen ihre Eingabe im selben Frame zurück. */
    var state: LoanEditorState by mutableStateOf(initialState(LocalDate.now(clock), personId))
        private set

    init {
        viewModelScope.launch {
            persons.observeAll(includeArchived = true).collect { all ->
                state = state.copy(people = all.map { it.person })
            }
        }
        if (loanId != null) viewModelScope.launch { load(loanId) }
    }

    /** Ohne Wirkung, solange geladen oder schon gespeichert wird. */
    fun change(transform: LoanDraft.() -> LoanDraft) {
        if (state.status != LoanEditorStatus.READY) return
        state = state.copy(draft = state.draft.transform())
        savedState[DRAFT_KEY] = encode(state.draft)
        savedState[BASELINE_KEY] = encode(state.baseline)
    }

    /** Verkleinert das Foto hinter [source] (Kamera oder Galerie) und nimmt die Kopie in den Entwurf. */
    fun keepPhoto(source: String) {
        if (state.status != LoanEditorStatus.READY) return
        state = state.copy(photo = PhotoState.LOADING)
        viewModelScope.launch {
            val kept = photos.keep(source)
            state = state.copy(photo = if (kept == null) PhotoState.FAILED else PhotoState.IDLE)
            if (kept != null) change { copy(photoUri = kept) }
        }
    }

    /** Weder Kamera noch Galerie ließen sich öffnen. */
    fun noPhotoApp() {
        state = state.copy(photo = PhotoState.NO_APP)
    }

    /** Doppeltes Antippen speichert nur einmal: Danach ist der Zustand nicht mehr `READY`. */
    fun save() = finish { current ->
        if (current == null) loans.add(state.draft.toNew()) else loans.update(state.draft.applyTo(current))
    }

    /** Übernimmt die Eingaben und hält fest, dass es heute zurückkam. */
    fun markReturned() = finish(onlyEditing = true) { current ->
        loans.update(state.draft.applyTo(checkNotNull(current)).copy(returnedOn = LocalDate.now(clock)))
    }

    /** Übernimmt die Eingaben; die Leihe ist wieder offen. */
    fun markOpen() = finish(onlyEditing = true) { current ->
        loans.update(state.draft.applyTo(checkNotNull(current)).copy(returnedOn = null))
    }

    /** Ohne Rückgängig; das Foto verschwindet beim nächsten Aufräumen. */
    fun delete() {
        val id = loanId ?: return
        if (state.status != LoanEditorStatus.READY) return
        state = state.copy(status = LoanEditorStatus.SAVING)
        viewModelScope.launch {
            loans.delete(id)
            state = state.copy(status = LoanEditorStatus.DELETED)
        }
    }

    /**
     * Speichert über [write] mit der gespeicherten Leihe (`null` bei einer neuen). Gibt es die Leihe nicht mehr, endet
     * der Editor in `MISSING`.
     */
    private fun finish(onlyEditing: Boolean = false, write: suspend (Loan?) -> Unit) {
        if (!state.canSave || (onlyEditing && loanId == null)) return
        state = state.copy(status = LoanEditorStatus.SAVING)
        viewModelScope.launch {
            val current = loanId?.let { loans.get(it) }
            val missing = loanId != null && current == null
            if (!missing) write(current)
            state = state.copy(status = if (missing) LoanEditorStatus.MISSING else LoanEditorStatus.SAVED)
        }
    }

    private suspend fun load(id: LoanId) {
        val loan = loans.get(id)
        state = if (loan == null) {
            state.copy(status = LoanEditorStatus.MISSING)
        } else {
            val loaded = LoanDraft.of(loan)
            state.copy(
                loan = loan,
                draft = restored(DRAFT_KEY) ?: loaded,
                baseline = restored(BASELINE_KEY) ?: loaded,
                status = LoanEditorStatus.READY,
            )
        }
    }

    private fun initialState(today: LocalDate, personId: PersonId?): LoanEditorState {
        val fresh = LoanDraft(lentOn = today, personId = personId)
        return LoanEditorState(
            draft = restored(DRAFT_KEY) ?: fresh,
            baseline = restored(BASELINE_KEY) ?: fresh,
            today = today,
            editing = loanId != null,
            status = if (loanId == null) LoanEditorStatus.READY else LoanEditorStatus.LOADING,
        )
    }

    private fun restored(key: String): LoanDraft? =
        savedState.get<String>(key)?.let { Json.decodeFromString<SavedLoanDraft>(it).toDraft() }

    private fun encode(draft: LoanDraft): String = Json.encodeToString(SavedLoanDraft.of(draft))

    private companion object {
        const val DRAFT_KEY = "loan.draft"
        const val BASELINE_KEY = "loan.baseline"
    }
}
