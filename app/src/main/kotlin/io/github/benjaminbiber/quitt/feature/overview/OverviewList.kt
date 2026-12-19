package io.github.benjaminbiber.quitt.feature.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import io.github.benjaminbiber.quitt.ui.components.GroupToggle
import io.github.benjaminbiber.quitt.ui.components.LoanRow
import io.github.benjaminbiber.quitt.ui.components.PersonBalanceRow
import io.github.benjaminbiber.quitt.ui.components.SectionLabel

/** Platz am Listenende, damit die Knöpfe nie die letzte Zeile verdecken; mehr, wenn sie höher sind. */
private val LIST_END_PADDING = 104.dp

/** Kopf, Personen und Ausgeliehenes in einer Liste; der Kopf scrollt mit. */
@Composable
internal fun OverviewList(
    state: OverviewState.Content,
    listState: LazyListState,
    onPerson: (PersonId) -> Unit,
    onSort: (OverviewSort) -> Unit,
    onLoan: (LoanId) -> Unit,
    endPadding: Dp = 0.dp,
) {
    var settledExpanded by rememberSaveable { mutableStateOf(false) }
    var archivedExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = maxOf(LIST_END_PADDING, endPadding))) {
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
        if (state.loans.isNotEmpty()) {
            item(key = "loans") { SectionLabel(stringResource(R.string.overview_loans)) }
            items(state.loans, key = { "loan-${it.loan.id.value}" }) { item ->
                LoanRow(item.loan, state.today, onClick = { onLoan(item.loan.id) }, personName = item.personName)
            }
        }
        if (state.settled.isNotEmpty()) {
            item(key = "settled") {
                GroupToggle(
                    text = stringResource(R.string.overview_settled, state.settled.size),
                    expanded = settledExpanded,
                    onToggle = { settledExpanded = !settledExpanded },
                )
            }
            if (settledExpanded) {
                items(state.settled, key = { it.person.id.value }) { person ->
                    PersonBalanceRow(person, state.today, onClick = { onPerson(person.person.id) })
                }
            }
        }
        if (state.archived.isNotEmpty()) {
            item(key = "archived") {
                GroupToggle(
                    text = stringResource(R.string.overview_archived, state.archived.size),
                    expanded = archivedExpanded,
                    onToggle = { archivedExpanded = !archivedExpanded },
                )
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
