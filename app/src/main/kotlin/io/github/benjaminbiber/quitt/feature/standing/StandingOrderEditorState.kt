package io.github.benjaminbiber.quitt.feature.standing

import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import java.time.LocalDate

/**
 * Was der Editor zeigt. [order] ist der Auftrag, der gerade geändert wird, sonst `null`; [baseline] der
 * Entwurf vor der ersten Eingabe. [people] enthält auch Archivierte.
 */
data class StandingOrderEditorState(
    val draft: StandingOrderDraft,
    val today: LocalDate,
    val baseline: StandingOrderDraft = draft,
    val order: StandingOrder? = null,
    val editing: Boolean = false,
    val people: List<Person> = emptyList(),
    val status: StandingEditorStatus = StandingEditorStatus.READY,
) {
    val person: Person? get() = people.firstOrNull { it.id == draft.personId }

    val personName: String get() = person?.name?.let(StandingOrdersViewModel::firstName).orEmpty()

    val paused: Boolean get() = order?.paused == true

    /** Die nächsten drei Termine, die noch nicht erledigt sind. */
    val upcoming: List<LocalDate> get() = draft.recurrence.upcoming(today, after = order?.processedUntil)

    /** Vergangene Termine, die nach dem Speichern sofort fällig werden; pausiert verfallen sie beim Fortsetzen. */
    val pastDue: Int get() = if (paused) 0 else draft.recurrence.pastDue(today, after = order?.processedUntil)

    val asks: Boolean get() = draft.mode == BookingMode.ASK

    val isDirty: Boolean get() = draft != baseline

    val canSave: Boolean get() = status == StandingEditorStatus.READY && draft.problem == null
}
