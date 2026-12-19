package io.github.benjaminbiber.quitt.feature.loan

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.feature.entry.DiscardDialog
import io.github.benjaminbiber.quitt.loan.CameraFiles
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route

/** Etwas verleihen oder ausleihen, mit [loanId] eine bestehende Leihe ändern, zurückmelden oder löschen. */
@Composable
fun LoanEditorScreen(navigator: QuittNavigator, personId: PersonId?, loanId: LoanId?) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val deps = EntryPointAccessors.fromApplication(context, LoanEntryPoint::class.java)
        LoanEditorViewModel(
            persons = deps.personRepository(),
            loans = deps.loanRepository(),
            photos = deps.loanPhotos(),
            clock = deps.clock(),
            savedState = createSavedStateHandle(),
            personId = personId,
            loanId = loanId,
        )
    }
    LoanEditorPage(viewModel, navigator)
}

/** Verbindet [viewModel] und [navigator]: Kamera, Galerie, Ergebnis des Pickers, Rückfrage beim Verlassen. */
@Composable
internal fun LoanEditorPage(viewModel: LoanEditorViewModel, navigator: QuittNavigator) {
    val state = viewModel.state
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val picked by navigator.pickedPersons.collectAsStateWithLifecycle()
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    // Übersteht den Prozesstod, während die Kamera offen ist.
    var cameraTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val target = cameraTarget
        cameraTarget = null
        if (taken && target != null) viewModel.keepPhoto(target)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.keepPhoto(uri.toString())
    }

    LaunchedEffect(picked) {
        picked?.let { ids ->
            ids.firstOrNull()?.let { id -> viewModel.change { copy(personId = id) } }
            navigator.consumePickedPersons()
        }
    }
    LaunchedEffect(state.status) {
        when (state.status) {
            LoanEditorStatus.SAVED -> {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                navigator.back()
            }
            LoanEditorStatus.DELETED -> navigator.back()
            else -> Unit
        }
    }

    val busy = state.status == LoanEditorStatus.SAVING
    val dirty = state.status == LoanEditorStatus.READY && state.isDirty
    val leave = {
        when {
            busy -> Unit
            dirty -> askDiscard = true
            else -> navigator.back()
        }
    }
    BackHandler(enabled = busy || dirty, onBack = leave)

    LoanEditorContent(
        state = state,
        actions = LoanEditorActions(
            onChange = viewModel::change,
            onBack = leave,
            onSave = viewModel::save,
            onPickPerson = { navigator.open(Route.PersonPicker(multiple = false)) },
            onTakePhoto = {
                val target = CameraFiles.newTarget(context)
                cameraTarget = target.toString()
                launchOr(viewModel::noPhotoApp) { camera.launch(target) }
            },
            onPickPhoto = {
                val request = PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    .build()
                launchOr(viewModel::noPhotoApp) { gallery.launch(request) }
            },
            onMarkReturned = viewModel::markReturned,
            onMarkOpen = viewModel::markOpen,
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

/** Ohne Kamera- oder Galerie-App wirft Android; dann sagt der Editor das, statt abzustürzen. */
private inline fun launchOr(onMissing: () -> Unit, launch: () -> Unit) {
    try {
        launch()
    } catch (_: ActivityNotFoundException) {
        onMissing()
    }
}
