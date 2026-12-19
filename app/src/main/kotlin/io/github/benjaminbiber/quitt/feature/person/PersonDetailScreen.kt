package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Seite „Person“: Saldo, Daueraufträge, Ausgeliehenes und Verlauf. Gibt es die Person nicht mehr, geht es zurück. */
@Composable
fun PersonDetailScreen(navigator: QuittNavigator, personId: PersonId) {
    val viewModel: PersonDetailViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lastDeleted by viewModel.lastDeleted.collectAsStateWithLifecycle()
    val lastReturned by viewModel.lastReturned.collectAsStateWithLifecycle()
    LaunchedEffect(state) {
        if (state == PersonDetailState.Gone) navigator.back()
    }
    PersonDetailContent(
        state = state,
        lastDeleted = lastDeleted,
        lastReturned = lastReturned,
        actions = PersonDetailActions(
            back = navigator::back,
            settle = { navigator.open(Route.Settle(personId.value)) },
            remind = { navigator.open(Route.Remind(personId.value)) },
            addEntry = { navigator.open(Route.EntryEditor(personId = personId.value)) },
            openEntry = { entry ->
                if (entry.kind == EntryKind.EXPENSE) navigator.open(Route.EntryEditor(entryId = entry.id.value))
            },
            openStandingOrder = { navigator.open(Route.StandingOrderEditor(orderId = it.value)) },
            deleteEntry = viewModel::deleteEntry,
            undoDelete = viewModel::undoDelete,
            dismissUndo = viewModel::dismissUndo,
            rename = viewModel::rename,
            toggleArchived = viewModel::toggleArchived,
            deletePerson = viewModel::deletePerson,
            addLoan = { navigator.open(Route.LoanEditor(personId = personId.value)) },
            openLoan = { navigator.open(Route.LoanEditor(loanId = it.value)) },
            returnLoan = viewModel::returnLoan,
            undoReturn = viewModel::undoReturn,
            dismissReturnUndo = viewModel::dismissReturnUndo,
        ),
    )
}
