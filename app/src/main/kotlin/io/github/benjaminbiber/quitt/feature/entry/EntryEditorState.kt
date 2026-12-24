package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.LocalDate

/**
 * Was der Editor zeigt. [baseline] ist der Entwurf vor der ersten Eingabe, [entry] die Buchung, die
 * gerade geändert wird, sonst `null`. [people] enthält auch Archivierte. [distributing]: Der Entwurf kommt aus einer
 * Anschaffung, ihr Betrag steht fest.
 */
data class EntryEditorState(
    val draft: EntryDraft,
    val today: LocalDate,
    val baseline: EntryDraft = draft,
    val editing: Boolean = false,
    val entry: Entry? = null,
    val people: List<PersonBalance> = emptyList(),
    val status: EditorStatus = EditorStatus.READY,
    val distributing: Boolean = false,
) {
    val selected: List<Person>
        get() = draft.persons.mapNotNull { id -> people.firstOrNull { it.person.id == id }?.person }

    /** Bis zu vier zuletzt benutzte Personen, solange noch niemand gewählt ist. */
    val suggestions: List<Person>
        get() = if (draft.persons.isNotEmpty()) {
            emptyList()
        } else {
            people.filter { !it.person.archived && it.lastEntryDate != null }
                .sortedByDescending { it.lastEntryDate }
                .take(MAX_SUGGESTIONS)
                .map { it.person }
        }

    val isDirty: Boolean get() = draft != baseline

    val canSave: Boolean get() = status == EditorStatus.READY && draft.problem == null

    /** Vorname; haben zwei angezeigte Personen denselben, der ganze Name. */
    fun shortName(id: PersonId): String {
        val shown = selected + suggestions
        val name = shown.firstOrNull { it.id == id }?.name.orEmpty()
        val first = firstName(name)
        return if (shown.count { firstName(it.name) == first } > 1) name else first
    }

    private fun firstName(name: String): String = name.trim().substringBefore(' ')

    private companion object {
        const val MAX_SUGGESTIONS = 4
    }
}
