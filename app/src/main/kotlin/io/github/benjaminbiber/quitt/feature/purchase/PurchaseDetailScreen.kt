package io.github.benjaminbiber.quitt.feature.purchase

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Seite einer Anschaffung: Summe, Positionen, wer mitzahlt. Gibt es sie nicht mehr, geht es zurück. */
@Composable
fun PurchaseDetailScreen(navigator: QuittNavigator, purchaseId: PurchaseId) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, PurchaseEntryPoint::class.java)
        PurchaseDetailViewModel(deps.purchaseRepository(), deps.clock(), purchaseId)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state) {
        if (state == PurchaseDetailState.Gone) navigator.back()
    }
    PurchaseDetailContent(
        state = state,
        actions = PurchaseDetailActions(
            onBack = navigator::back,
            onEdit = { navigator.open(Route.PurchaseEditor(purchaseId.value)) },
            onDelete = viewModel::delete,
            onAddItem = { navigator.open(Route.PurchaseItemEditor(purchaseId.value)) },
            onOpenItem = { navigator.open(Route.PurchaseItemEditor(purchaseId.value, it.value)) },
            onDistribute = { navigator.open(Route.EntryEditor(purchaseId = purchaseId.value)) },
        ),
    )
}
