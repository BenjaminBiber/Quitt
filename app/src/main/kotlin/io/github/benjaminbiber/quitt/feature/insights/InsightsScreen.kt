package io.github.benjaminbiber.quitt.feature.insights

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.insights.InsightsPeriod
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.components.EmptyState
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route
import java.time.YearMonth

/** Reiter „Auswertung“: wann und wofür ausgelegt wurde und wer die größten offenen Posten hat (FR-21). */
@Composable
fun InsightsScreen(navigator: QuittNavigator) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, InsightsEntryPoint::class.java)
        InsightsViewModel(deps.personRepository(), deps.entryRepository(), deps.clock())
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    InsightsContent(
        state = state,
        onPeriod = viewModel::selectPeriod,
        onMonth = viewModel::toggleMonth,
        onPerson = { navigator.open(Route.PersonDetail(it.value)) },
        onAdd = { navigator.open(Route.EntryEditor()) },
    )
}

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun InsightsContent(
    state: InsightsState,
    onPeriod: (InsightsPeriod) -> Unit,
    onMonth: (YearMonth) -> Unit,
    onPerson: (PersonId) -> Unit,
    onAdd: () -> Unit,
) {
    PageScaffold(title = stringResource(R.string.insights_title), onBack = null) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                InsightsState.Loading -> Unit
                InsightsState.Empty -> EmptyState(
                    text = stringResource(R.string.insights_empty),
                    actionLabel = stringResource(R.string.insights_add),
                    onAction = onAdd,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
                is InsightsState.Content -> InsightsPage(state, onPeriod, onMonth, onPerson)
            }
        }
    }
}
