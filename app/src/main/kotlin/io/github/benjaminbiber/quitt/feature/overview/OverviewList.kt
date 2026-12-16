package io.github.benjaminbiber.quitt.feature.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import io.github.benjaminbiber.quitt.ui.components.PersonBalanceRow
import io.github.benjaminbiber.quitt.ui.components.SectionLabel

/** Platz am Listenende, damit der Hauptknopf nie die letzte Zeile verdeckt. */
private val LIST_END_PADDING = 104.dp

/** Kopf und Personen in einer Liste; der Kopf scrollt mit. */
@Composable
internal fun OverviewList(
    state: OverviewState.Content,
    listState: LazyListState,
    onPerson: (PersonId) -> Unit,
    onSort: (OverviewSort) -> Unit,
) {
    var settledExpanded by rememberSaveable { mutableStateOf(false) }
    var archivedExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = LIST_END_PADDING)) {
        item(key = "header") { OverviewHeader(state.total, state.incoming, state.outgoing) }
        if (state.open.isNotEmpty()) {
            item(key = "open") {
                SectionLabel(
                    text = stringResource(R.string.overview_open),
                    trailing = { SortMenu(state.sort, onSort) },
                )
            }
            items(state.open, key = { it.person.id.value }) { person ->
                PersonBalanceRow(person, state.today, onClick = { onPerson(person.person.id) })
            }
        }
        if (state.settled.isNotEmpty()) {
            item(key = "settled") {
                GroupToggle(stringResource(R.string.overview_settled, state.settled.size), settledExpanded) {
                    settledExpanded = !settledExpanded
                }
            }
            if (settledExpanded) {
                items(state.settled, key = { it.person.id.value }) { person ->
                    PersonBalanceRow(person, state.today, onClick = { onPerson(person.person.id) })
                }
            }
        }
        if (state.archived.isNotEmpty()) {
            item(key = "archived") {
                GroupToggle(stringResource(R.string.overview_archived, state.archived.size), archivedExpanded) {
                    archivedExpanded = !archivedExpanded
                }
            }
            if (archivedExpanded) {
                if (state.archived.any { !it.balance.isZero }) item(key = "archived_hint") { ArchivedHint() }
                items(state.archived, key = { it.person.id.value }) { person ->
                    PersonBalanceRow(person, state.today, onClick = { onPerson(person.person.id) })
                }
            }
        }
    }
}

@Composable
private fun SortMenu(sort: OverviewSort, onSort: (OverviewSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.overview_sort_description)
    Box {
        Text(
            text = stringResource(sort.label),
            modifier = Modifier
                .clickable(onClickLabel = description, role = Role.Button) { open = true }
                .minimumInteractiveComponentSize()
                .wrapContentSize(),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            OverviewSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        open = false
                        onSort(option)
                    },
                )
            }
        }
    }
}

private val OverviewSort.label: Int
    get() = when (this) {
        OverviewSort.AMOUNT -> R.string.overview_sort_amount
        OverviewSort.NAME -> R.string.overview_sort_name
        OverviewSort.RECENT -> R.string.overview_sort_recent
    }

/** Offene Beträge im Archiv fehlen in den Summen; das steht hier, damit es nicht still passiert. */
@Composable
private fun ArchivedHint() {
    Text(
        text = stringResource(R.string.overview_archived_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 6.dp),
    )
}

/** „Quitt (3)“ oder „Archiviert (1)“, klappt die Gruppe auf und zu. */
@Composable
private fun GroupToggle(text: String, expanded: Boolean, onToggle: () -> Unit) {
    val action = stringResource(if (expanded) R.string.overview_group_collapse else R.string.overview_group_expand)
    Row(
        modifier = Modifier
            .padding(top = 10.dp)
            .fillMaxWidth()
            .clickable(onClickLabel = action, role = Role.Button, onClick = onToggle)
            .heightIn(min = 48.dp)
            .padding(start = 24.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
