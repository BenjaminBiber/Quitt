package io.github.benjaminbiber.quitt.feature.standing

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.feature.entry.DiscardDialog
import io.github.benjaminbiber.quitt.ui.components.label
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Neuen Dauerauftrag anlegen oder mit [orderId] einen bestehenden ändern, pausieren oder löschen. */
@Composable
fun StandingOrderEditorScreen(navigator: QuittNavigator, orderId: StandingOrderId?, personId: PersonId?) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, StandingEntryPoint::class.java)
        StandingOrderEditorViewModel(
            persons = deps.personRepository(),
            orders = deps.standingOrderRepository(),
            processor = deps.standingOrderProcessor(),
            notifier = deps.standingOrderNotifier(),
            clock = deps.clock(),
            orderId = orderId,
            personId = personId,
            categoryName = { context.getString(it.label) },
        )
    }
    StandingOrderEditorPage(viewModel, navigator)
}

/**
 * Verbindet [viewModel] und [navigator]: Ergebnis des Pickers, Rückfrage beim Verlassen, nach dem Speichern
 * einmal die Frage nach Benachrichtigungen (nur bei „vorher fragen“), dann Schließen.
 */
@Composable
internal fun StandingOrderEditorPage(viewModel: StandingOrderEditorViewModel, navigator: QuittNavigator) {
    val state = viewModel.state
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val picked by navigator.pickedPersons.collectAsStateWithLifecycle()
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        navigator.back()
    }

    LaunchedEffect(picked) {
        picked?.let { ids ->
            ids.firstOrNull()?.let { id -> viewModel.change { copy(personId = id) } }
            navigator.consumePickedPersons()
        }
    }
    LaunchedEffect(state.status) {
        when (state.status) {
            StandingEditorStatus.SAVED -> {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                if (state.draft.mode == BookingMode.ASK && shouldAskNotificationPermission(context)) {
                    markNotificationPermissionAsked(context)
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    navigator.back()
                }
            }
            StandingEditorStatus.DELETED -> navigator.back()
            else -> Unit
        }
    }

    val busy = state.status == StandingEditorStatus.SAVING
    val dirty = state.status == StandingEditorStatus.READY && state.isDirty
    val leave = {
        when {
            busy -> Unit
            dirty -> askDiscard = true
            else -> navigator.back()
        }
    }
    BackHandler(enabled = busy || dirty, onBack = leave)

    StandingOrderEditorContent(
        state = state,
        actions = StandingOrderEditorActions(
            onChange = viewModel::change,
            onBack = leave,
            onSave = viewModel::save,
            onPickPerson = { navigator.open(Route.PersonPicker(multiple = false)) },
            onPause = viewModel::pause,
            onResume = viewModel::resume,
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
