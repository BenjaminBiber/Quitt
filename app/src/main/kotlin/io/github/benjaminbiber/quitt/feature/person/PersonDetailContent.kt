package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Inventory2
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.ui.components.AddButton
import io.github.benjaminbiber.quitt.ui.components.AddButtons
import io.github.benjaminbiber.quitt.ui.components.GroupToggle
import io.github.benjaminbiber.quitt.ui.components.LoanRow
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.SectionLabel
import io.github.benjaminbiber.quitt.ui.format.loanTitle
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
    lastReturned: Loan? = null,
) {
    val loaded = state as? PersonDetailState.Loaded
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbar(snackbar, lastDeleted, actions)
    ReturnSnackbar(snackbar, lastReturned, actions)
    PageScaffold(
        title = null,
        onBack = actions.back,
        modifier = modifier,
        actions = { if (loaded != null) PersonMenu(loaded, actions) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            var buttonsHeight by remember { mutableStateOf(0.dp) }
            if (loaded != null) History(loaded, actions, endPadding = buttonsHeight + 40.dp)
            Column(
                modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp),
                horizontalAlignment = Alignment.End,
            ) {
                SnackbarHost(snackbar)
                if (loaded != null) {
                    AddButtons(
                        secondary = {
                            AddButton(
                                text = stringResource(R.string.person_lend),
                                onClick = actions.addLoan,
                                icon = Icons.Rounded.Inventory2,
                                secondary = true,
                            )
                        },
                        primary = { AddButton(stringResource(R.string.person_add_entry), actions.addEntry) },
                        onHeight = { buttonsHeight = it },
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

/** „Bohrmaschine ist zurück“ mit „Rückgängig“. */
@Composable
private fun ReturnSnackbar(snackbar: SnackbarHostState, lastReturned: Loan?, actions: PersonDetailActions) {
    val message = lastReturned?.let { stringResource(R.string.person_loan_returned, loanTitle(it)) }
    val undo = stringResource(R.string.person_undo)
    LaunchedEffect(lastReturned) {
        if (message == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) actions.undoReturn() else actions.dismissReturnUndo()
    }
}

@Composable
private fun History(state: PersonDetailState.Loaded, actions: PersonDetailActions, endPadding: Dp) {
    var returnedExpanded by rememberSaveable { mutableStateOf(false) }
    // Mindestens 120 dp, bei großer Schrift so viel, wie die Knöpfe hoch sind.
    LazyColumn(contentPadding = PaddingValues(bottom = maxOf(120.dp, endPadding))) {
        item(key = "header") {
            PersonHeader(state.person, onSettle = actions.settle, onRemind = actions.remind)
        }
        item(key = "gap") { Box(Modifier.height(16.dp)) }
        items(state.standingOrders, key = { "order-${it.id.value}" }) { order ->
            StandingOrderRow(order, state.today, onClick = { actions.openStandingOrder(order.id) })
        }
        if (state.openLoans.isNotEmpty() || state.returnedLoans.isNotEmpty()) {
            item(key = "loans") { SectionLabel(stringResource(R.string.person_loans)) }
        }
        items(state.openLoans, key = { "loan-${it.id.value}" }) { loan ->
            LoanRow(
                loan = loan,
                today = state.today,
                onClick = { actions.openLoan(loan.id) },
                trailing = { ReturnButton(loan, onReturn = { actions.returnLoan(loan.id) }) },
            )
        }
        if (state.returnedLoans.isNotEmpty()) {
            item(key = "loans-returned") {
                GroupToggle(
                    text = stringResource(R.string.person_loans_returned, state.returnedLoans.size),
                    expanded = returnedExpanded,
                    onToggle = { returnedExpanded = !returnedExpanded },
                )
            }
            if (returnedExpanded) {
                items(state.returnedLoans, key = { "loan-${it.id.value}" }) { loan ->
                    LoanRow(loan, state.today, onClick = { actions.openLoan(loan.id) })
                }
            }
        }
        if (state.months.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.person_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
        state.months.forEach { group ->
            item(key = "month-${group.month}") {
                SectionLabel(monthTitle(group.month, state.today))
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
            loanCount = state.openLoans.size + state.returnedLoans.size,
            onConfirm = {
                dialog = DialogKind.NONE
                actions.deletePerson()
            },
            onDismiss = { dialog = DialogKind.NONE },
        )
    }
}

private enum class DialogKind { NONE, RENAME, DELETE }

/** Haken neben einer offenen Leihe: Sie ist heute zurückgekommen. */
@Composable
private fun ReturnButton(loan: Loan, onReturn: () -> Unit) {
    // Volle 48 dp: Bei großer Schrift liegt der Knopf sonst unter „Verleihen“ und „Anschreiben“.
    IconButton(onClick = onReturn, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = stringResource(R.string.person_loan_return, loanTitle(loan)),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** „Dezember“, in einem anderen Jahr „Dezember 2025“. */
internal fun monthTitle(month: YearMonth, today: LocalDate, locale: Locale = Locale.GERMANY): String {
    val pattern = if (month.year == today.year) "LLLL" else "LLLL yyyy"
    return month.format(DateTimeFormatter.ofPattern(pattern, locale))
}
