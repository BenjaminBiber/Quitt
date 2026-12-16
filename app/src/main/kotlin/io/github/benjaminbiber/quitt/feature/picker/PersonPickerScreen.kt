package io.github.benjaminbiber.quitt.feature.picker

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Fragt erst nach der Berechtigung, wenn jemand „Kontakte freigeben“ antippt (FR-02). */
@Composable
fun PersonPickerScreen(navigator: QuittNavigator, multiple: Boolean) {
    val viewModel: PersonPickerViewModel = hiltViewModel()
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    var permission by remember { mutableStateOf(currentContactPermission(context)) }

    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        markContactPermissionAsked(context)
        permission = currentContactPermission(context)
    }
    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        viewModel.onSystemPick(uri, multiple)
    }

    // Zurück aus den Einstellungen kann die Berechtigung neu da sein.
    LifecycleResumeEffect(Unit) {
        permission = currentContactPermission(context)
        onPauseOrDispose {}
    }
    LaunchedEffect(permission) {
        if (permission == ContactPermission.Granted) viewModel.loadContacts()
    }
    LaunchedEffect(finished) {
        finished?.let(navigator::finishPicking)
    }

    PersonPickerContent(
        state = state,
        multiple = multiple,
        permission = permission,
        actions = PersonPickerActions(
            onBack = navigator::back,
            onQueryChange = viewModel::onQueryChange,
            onItemClick = { viewModel.onItemClick(it, multiple) },
            onConfirm = viewModel::confirm,
            onCreate = { viewModel.createNamed(it, multiple) },
            onGrantPermission = { requestPermission.launch(Manifest.permission.READ_CONTACTS) },
            onPickSingleContact = { pickContact.launch(null) },
            onOpenSettings = { openAppSettings(context) },
        ),
    )
}
