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
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import io.github.benjaminbiber.quitt.feature.entry.DiscardDialog
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Position hinzufügen, mit [itemId] eine bestehende ändern oder löschen (FR-75). */
@Composable
fun PurchaseItemEditorScreen(navigator: QuittNavigator, purchaseId: PurchaseId, itemId: PurchaseItemId?) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, PurchaseEntryPoint::class.java)
        PurchaseItemEditorViewModel(
            purchases = deps.purchaseRepository(),
            clock = deps.clock(),
            savedState = createSavedStateHandle(),
            purchaseId = purchaseId,
            itemId = itemId,
            fallbackTitle = context.getString(R.string.purchase_item),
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
            }
            PurchaseEditorStatus.DELETED -> navigator.back()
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

    PurchaseItemEditorContent(
        state = state,
        actions = PurchaseItemEditorActions(
            onChange = viewModel::change,
            onBack = leave,
            onSave = viewModel::save,
            onDelete = viewModel::delete,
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
