package io.github.benjaminbiber.quitt.feature.loan

import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.feature.person.firstName
import java.time.LocalDate

/**
 * Was der Editor zeigt. [loan] ist die Leihe, die gerade geändert wird, sonst `null`; [baseline] der Entwurf vor der
 * ersten Eingabe. [people] enthält auch Archivierte.
 */
data class LoanEditorState(
    val draft: LoanDraft,
    val today: LocalDate,
    val baseline: LoanDraft = draft,
    val loan: Loan? = null,
    val editing: Boolean = false,
    val people: List<Person> = emptyList(),
    val status: LoanEditorStatus = LoanEditorStatus.READY,
    val photo: PhotoState = PhotoState.IDLE,
) {
    val person: Person? get() = people.firstOrNull { it.id == draft.personId }

    val personName: String get() = person?.name?.let(::firstName).orEmpty()

    val returned: Boolean get() = loan?.isReturned == true

    val isDirty: Boolean get() = draft != baseline

    /** Solange ein Foto noch abgelegt wird, wartet das Speichern, sonst ginge es verloren. */
    val canSave: Boolean
        get() = status == LoanEditorStatus.READY && draft.problem == null && photo != PhotoState.LOADING
}
