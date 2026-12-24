package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.data.model.PersonId

/** Was sich auf der Seite tun lässt. [onRepeat] blendet den Chip „Wiederholen“ ein (nicht beim Ändern und Aufteilen). */
class EntryEditorActions(
    val onChange: (EntryDraft.() -> EntryDraft) -> Unit = {},
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onPickPersons: () -> Unit = {},
    val onRepeat: (() -> Unit)? = null,
) {
    fun togglePerson(id: PersonId, selected: Boolean) =
        onChange { if (selected) removePerson(id) else addPersons(listOf(id)) }
}
