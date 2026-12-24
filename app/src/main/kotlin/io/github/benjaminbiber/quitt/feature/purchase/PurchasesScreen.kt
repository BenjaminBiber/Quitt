package io.github.benjaminbiber.quitt.feature.purchase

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
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.ui.components.AddButton
import io.github.benjaminbiber.quitt.ui.components.EmptyState
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Reiter „Anschaffungen“: was ich bezahlt habe und noch aufteilen kann, darunter das schon Aufgeteilte. */
@Composable
fun PurchasesScreen(navigator: QuittNavigator) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, PurchaseEntryPoint::class.java)
        PurchasesViewModel(deps.purchaseRepository(), deps.clock())
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    PurchasesContent(
        state = state,
        onAdd = { navigator.open(Route.PurchaseEditor()) },
        onOpen = { navigator.open(Route.PurchaseEditor(purchaseId = it.value)) },
        onDistribute = { navigator.open(Route.EntryEditor(purchaseId = it.value)) },
    )
}

/** Zustandslose Seite, damit Tests und Bilder ohne Datenbank auskommen. */
@Composable
fun PurchasesContent(
    state: PurchasesState,
    onAdd: () -> Unit,
    onOpen: (PurchaseId) -> Unit,
    onDistribute: (PurchaseId) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    PageScaffold(title = stringResource(R.string.purchase_title), onBack = null) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                PurchasesState.Loading -> Unit
                PurchasesState.Empty -> EmptyState(
                    text = stringResource(R.string.purchase_empty),
                    actionLabel = stringResource(R.string.purchase_add),
                    onAction = onAdd,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
                is PurchasesState.Content -> {
                    PurchasesList(state, listState, onOpen, onDistribute)
                    val expanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
                    AddButton(
                        text = stringResource(R.string.purchase_add),
                        onClick = onAdd,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                        expanded = expanded,
                    )
                }
            }
        }
    }
}
