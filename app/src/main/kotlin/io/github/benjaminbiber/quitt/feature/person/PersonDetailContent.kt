package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Zustandslose Seite „Person“, auch für Bilder und Tests. */
@Composable
fun PersonDetailContent(
    state: PersonDetailState,
    lastDeleted: Entry?,
    actions: PersonDetailActions,
    modifier: Modifier = Modifier,
) {
    val loaded = state as? PersonDetailState.Loaded
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbar(snackbar, lastDeleted, actions)
    PageScaffold(
        title = null,
        onBack = actions.back,
        modifier = modifier,
        actions = { if (loaded != null) PersonMenu(loaded, actions) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (loaded != null) History(loaded, actions)
            Column(
                modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp),
                horizontalAlignment = Alignment.End,
            ) {
                SnackbarHost(snackbar)
                if (loaded != null) {
                    QuittButton(
                        text = stringResource(R.string.person_add_entry),
                        onClick = actions.addEntry,
                        icon = Icons.Rounded.Add,
                        modifier = Modifier.height(58.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UndoSnackbar(snackbar: SnackbarHostState, lastDeleted: Entry?, actions: PersonDetailActions) {
    val message = lastDeleted?.let { stringResource(R.string.person_entry_deleted, it.title) }
    val undo = stringResource(R.string.person_undo)
    LaunchedEffect(lastDeleted) {
        if (message == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) actions.undoDelete() else actions.dismissUndo()
    }
}

@Composable
private fun History(state: PersonDetailState.Loaded, actions: PersonDetailActions) {
    LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
        item(key = "header") {
            PersonHeader(state.person, onSettle = actions.settle, onRemind = actions.remind)
        }
        item(key = "gap") { Box(Modifier.height(16.dp)) }
        items(state.standingOrders, key = { "order-${it.id.value}" }) { order ->
            StandingOrderRow(order, state.today, onClick = { actions.openStandingOrder(order.id) })
        }
        if (state.months.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.person_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                )
            }
        }
        state.months.forEach { group ->
            item(key = "month-${group.month}") {
                Text(
                    text = monthTitle(group.month, state.today),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 4.dp)
                        .semantics { heading() },
                )
            }
            items(group.entries, key = { "entry-${it.id.value}" }) { entry ->
                EntryRow(
                    entry = entry,
                    today = state.today,
                    onClick = if (entry.kind == EntryKind.EXPENSE) ({ actions.openEntry(entry) }) else null,
                    onDelete = { actions.deleteEntry(entry.id) },
                )
            }
        }
    }
}

@Composable
private fun PersonMenu(state: PersonDetailState.Loaded, actions: PersonDetailActions) {
    var open by remember { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf(DialogKind.NONE) }
    val person = state.person.person
    IconButton(onClick = { open = true }) {
        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.person_menu))
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.person_rename)) },
            onClick = {
                open = false
                dialog = DialogKind.RENAME
            },
        )
        DropdownMenuItem(
            text = {
                Text(stringResource(if (person.archived) R.string.person_unarchive else R.string.person_archive))
            },
            onClick = {
                open = false
                actions.toggleArchived()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.person_delete)) },
            onClick = {
                open = false
                dialog = DialogKind.DELETE
            },
        )
    }
    when (dialog) {
        DialogKind.NONE -> Unit
        DialogKind.RENAME -> RenameDialog(
            name = person.name,
            onConfirm = {
                actions.rename(it)
                dialog = DialogKind.NONE
            },
            onDismiss = { dialog = DialogKind.NONE },
        )
        DialogKind.DELETE -> DeletePersonDialog(
            name = person.name,
            entryCount = state.person.entryCount,
            onConfirm = {
                dialog = DialogKind.NONE
                actions.deletePerson()
            },
            onDismiss = { dialog = DialogKind.NONE },
        )
    }
}

private enum class DialogKind { NONE, RENAME, DELETE }

/** „Dezember“, in einem anderen Jahr „Dezember 2025“. */
internal fun monthTitle(month: YearMonth, today: LocalDate, locale: Locale = Locale.GERMANY): String {
    val pattern = if (month.year == today.year) "LLLL" else "LLLL yyyy"
    return month.format(DateTimeFormatter.ofPattern(pattern, locale))
}
