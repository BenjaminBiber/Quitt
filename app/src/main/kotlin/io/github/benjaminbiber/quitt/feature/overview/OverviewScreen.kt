package io.github.benjaminbiber.quitt.feature.overview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.settings.OverviewSort
import io.github.benjaminbiber.quitt.ui.components.AddButton
import io.github.benjaminbiber.quitt.ui.components.AddButtons
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Startseite: Gesamtsaldo, Waage, Teilsummen, alle Personen mit offenem Saldo (FR-20) und Ausgeliehenes. */
@Composable
fun OverviewScreen(navigator: QuittNavigator) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, OverviewEntryPoint::class.java)
        OverviewViewModel(deps.personRepository(), deps.loanRepository(), deps.settingsRepository(), deps.clock())
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    OverviewContent(
        state = state,
        onPerson = { navigator.open(Route.PersonDetail(it.value)) },
        onAdd = { navigator.open(Route.EntryEditor()) },
        onSettings = { navigator.open(Route.SettingsPage) },
        onSort = viewModel::selectSort,
        onLend = { navigator.open(Route.LoanEditor()) },
        onLoan = { navigator.open(Route.LoanEditor(loanId = it.value)) },
    )
}

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun OverviewContent(
    state: OverviewState,
    onPerson: (PersonId) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    onSort: (OverviewSort) -> Unit,
    onLend: () -> Unit,
    onLoan: (LoanId) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    PageScaffold(
        title = stringResource(R.string.overview_title),
        onBack = null,
        actions = {
            IconButton(onClick = onSettings) {
                Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.overview_settings))
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                OverviewState.Loading -> Unit
                OverviewState.Empty -> OverviewEmpty(onAdd, onLend)
                is OverviewState.Content -> {
                    var buttonsHeight by remember { mutableStateOf(0.dp) }
                    OverviewList(state, listState, onPerson, onSort, onLoan, endPadding = buttonsHeight + 40.dp)
                    val expanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
                    AddButtons(
                        secondary = {
                            AddButton(
                                text = stringResource(R.string.overview_lend),
                                onClick = onLend,
                                expanded = expanded,
                                icon = Icons.Rounded.Inventory2,
                                secondary = true,
                            )
                        },
                        primary = {
                            AddButton(stringResource(R.string.overview_add), onClick = onAdd, expanded = expanded)
                        },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                        onHeight = { buttonsHeight = it },
                    )
                }
            }
        }
    }
}
