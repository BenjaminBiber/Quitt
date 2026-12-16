package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.ui.components.PersonAvatar
import io.github.benjaminbiber.quitt.ui.components.QuittChip

/**
 * Gewählte Personen, Antippen nimmt sie wieder heraus; ist noch niemand gewählt, Vorschläge. Dahinter
 * „Person“ zum Auswählen. Die Chips brechen um, damit er auch hinter vier Vorschlägen sichtbar bleibt.
 * Hat die andere Person bezahlt, bleibt es bei einer und der letzte Chip entfällt.
 */
@Composable
internal fun PersonChips(state: EntryEditorState, actions: EntryEditorActions) {
    if (state.editing) {
        state.selected.forEach { FixedPerson(it) }
        return
    }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.selected.forEach { PersonChip(it, state, selected = true, actions) }
        state.suggestions.forEach { PersonChip(it, state, selected = false, actions) }
        if (!state.draft.paidByOther || state.draft.persons.isEmpty()) {
            QuittChip(
                text = stringResource(R.string.entry_add_person),
                selected = false,
                onClick = actions.onPickPersons,
                leading = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
}

@Composable
private fun PersonChip(person: Person, state: EntryEditorState, selected: Boolean, actions: EntryEditorActions) {
    QuittChip(
        text = state.shortName(person.id),
        selected = selected,
        onClick = { actions.togglePerson(person.id, selected) },
        leading = { PersonAvatar(person.name, person.photoUri, size = 24.dp) },
    )
}

/** Beim Ändern steht die Person fest. */
@Composable
private fun FixedPerson(person: Person) {
    Row(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PersonAvatar(person.name, person.photoUri, size = 28.dp)
        Text(person.name, style = MaterialTheme.typography.titleMedium)
    }
}
