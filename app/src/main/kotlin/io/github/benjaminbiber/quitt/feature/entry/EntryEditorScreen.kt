package io.github.benjaminbiber.quitt.feature.entry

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceInput
import io.github.benjaminbiber.quitt.ui.components.label
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/**
 * Neue Ausgabe anschreiben, mit [entryId] eine bestehende Buchung ändern (FR-10 bis FR-13) oder mit [purchaseId] eine
 * Anschaffung aufteilen (FR-71).
 */
@Composable
fun EntryEditorScreen(
    navigator: QuittNavigator,
    personId: PersonId?,
    entryId: EntryId?,
    purchaseId: PurchaseId? = null,
) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, EntryEditorEntryPoint::class.java)
        EntryEditorViewModel(
            persons = deps.personRepository(),
            entries = deps.entryRepository(),
            purchases = deps.purchaseRepository(),
            orders = deps.standingOrderRepository(),
            processor = deps.standingOrderProcessor(),
            clock = deps.clock(),
            savedState = createSavedStateHandle(),
            personId = personId,
            entryId = entryId,
            purchaseId = purchaseId,
            categoryName = { context.getString(it.label) },
        )
    }
    EntryEditorPage(viewModel, navigator)
}

/** Verbindet [viewModel] und [navigator]: Ergebnis des Pickers, Rückfrage beim Verlassen, Schließen. */
@Composable
internal fun EntryEditorPage(viewModel: EntryEditorViewModel, navigator: QuittNavigator) {
    val state = viewModel.state
    val haptics = LocalHapticFeedback.current
    val picked by navigator.pickedPersons.collectAsStateWithLifecycle()
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    var showRepeat by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(picked) {
        picked?.let { ids ->
            viewModel.change { addPersons(ids) }
            navigator.consumePickedPersons()
        }
    }
    LaunchedEffect(state.status) {
        if (state.status == EditorStatus.SAVED) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            navigator.back()
        }
    }

    val leave = {
        when {
            state.status == EditorStatus.SAVING -> Unit
            state.status == EditorStatus.READY && state.isDirty -> askDiscard = true
            else -> navigator.back()
        }
    }
    BackHandler(
        enabled = state.status == EditorStatus.SAVING || (state.status == EditorStatus.READY && state.isDirty),
        onBack = leave,
    )

    EntryEditorContent(
        state = state,
        actions = EntryEditorActions(
            onChange = viewModel::change,
            onBack = leave,
            onSave = viewModel::save,
            onPickPersons = { navigator.open(Route.PersonPicker(multiple = !state.draft.paidByOther)) },
            // Beim Ändern einer Buchung und bei einer Anschaffung gibt es nichts zu wiederholen.
            onRepeat = if (state.editing || state.distributing) null else ({ showRepeat = true }),
        ),
    )
    if (showRepeat && !state.editing) {
        RepeatSheet(
            initial = state.draft.repeatInput ?: RecurrenceInput(start = state.draft.date),
            today = state.today,
            onApply = { input -> viewModel.change { copy(repeat = input) } },
            onRemove = { viewModel.change { copy(repeat = null) } },
            onDismiss = { showRepeat = false },
        )
    }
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
