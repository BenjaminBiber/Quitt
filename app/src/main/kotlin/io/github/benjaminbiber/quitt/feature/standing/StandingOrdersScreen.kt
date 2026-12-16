package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.standing.PendingOccurrence
import io.github.benjaminbiber.quitt.ui.components.AddButton
import io.github.benjaminbiber.quitt.ui.components.EmptyState
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Reiter „Daueraufträge“: Monatssumme, offene Nachfragen, laufende, pausierte und beendete Aufträge. */
@Composable
fun StandingOrdersScreen(navigator: QuittNavigator) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, StandingEntryPoint::class.java)
        StandingOrdersViewModel(
            orders = deps.standingOrderRepository(),
            persons = deps.personRepository(),
            processor = deps.standingOrderProcessor(),
            actions = deps.standingOrderActionHandler(),
            clock = deps.clock(),
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    StandingOrdersContent(
        state = state,
        onAnswer = viewModel::answer,
        onOpen = { navigator.open(Route.StandingOrderEditor(orderId = it.value)) },
        onAdd = { navigator.open(Route.StandingOrderEditor()) },
    )
}

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun StandingOrdersContent(
    state: StandingOrdersState,
    onAnswer: (PendingOccurrence, Boolean) -> Unit,
    onOpen: (StandingOrderId) -> Unit,
    onAdd: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    PageScaffold(title = stringResource(R.string.standing_title), onBack = null) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                StandingOrdersState.Loading -> Unit
                StandingOrdersState.Empty -> EmptyState(
                    text = stringResource(R.string.standing_empty),
                    actionLabel = stringResource(R.string.standing_add),
                    onAction = onAdd,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
                is StandingOrdersState.Content -> {
                    StandingOrdersList(state, listState, onAnswer, onOpen)
                    val expanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
                    AddButton(
                        text = stringResource(R.string.standing_add),
                        onClick = onAdd,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                        expanded = expanded,
                    )
                }
            }
        }
    }
}
