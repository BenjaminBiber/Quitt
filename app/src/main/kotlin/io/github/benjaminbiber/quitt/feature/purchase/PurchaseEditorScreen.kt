package io.github.benjaminbiber.quitt.feature.purchase

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.feature.entry.DiscardDialog
import io.github.benjaminbiber.quitt.ui.components.label
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Anschaffung festhalten, mit [purchaseId] eine bestehende ändern (FR-70, FR-73). */
@Composable
fun PurchaseEditorScreen(navigator: QuittNavigator, purchaseId: PurchaseId?) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, PurchaseEntryPoint::class.java)
        PurchaseEditorViewModel(
            purchases = deps.purchaseRepository(),
            clock = deps.clock(),
            savedState = createSavedStateHandle(),
            purchaseId = purchaseId,
            categoryName = { context.getString(it.label) },
        )
    }
    val state = viewModel.state
    val haptics = LocalHapticFeedback.current
    var askDiscard by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.status) {
        when (state.status) {
            PurchaseEditorStatus.SAVED -> {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                navigator.back()
                state.collecting?.let { navigator.open(Route.PurchaseDetail(it.value)) }
            }
            else -> Unit
        }
    }

    val busy = state.status == PurchaseEditorStatus.SAVING
    val dirty = state.status == PurchaseEditorStatus.READY && state.isDirty
    val leave = {
        when {
            busy -> Unit
            dirty -> askDiscard = true
            else -> navigator.back()
        }
    }
    BackHandler(enabled = busy || dirty, onBack = leave)

    PurchaseEditorContent(
        state = state,
        actions = PurchaseEditorActions(
            onChange = viewModel::change,
            onBack = leave,
            onSave = viewModel::save,
        ),
    )
    if (askDiscard) {
        DiscardDialog(
            onDiscard = {
                askDiscard = false
                navigator.back()
            },
            onKeep = { askDiscard = false },
        )
    }
}
