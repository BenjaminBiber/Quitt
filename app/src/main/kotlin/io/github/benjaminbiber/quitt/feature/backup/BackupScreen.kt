package io.github.benjaminbiber.quitt.feature.backup

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Seite „Sicherung“ (FR-52). Dateien wählt der Dialog des Systems, deshalb braucht es keine Berechtigung. */
@Composable
fun BackupScreen(navigator: QuittNavigator) {
    val context = LocalContext.current.applicationContext
    val viewModel = viewModel {
        val dependencies = EntryPointAccessors.fromApplication(context, BackupEntryPoint::class.java)
        BackupViewModel(dependencies.backupService(), dependencies.clock())
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::save)
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::saveCsv)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::open)
    }
    BackupContent(
        state = state,
        actions = BackupActions(
            onBack = navigator::back,
            onSave = { save.launchOr(viewModel.fileName("json"), viewModel::noFileApp) },
            // Viele Datei-Anbieter kennen JSON nicht und melden einen anderen Typ; geprüft wird der Inhalt.
            onRestore = { open.launchOr(arrayOf("*/*"), viewModel::noFileApp) },
            onCsv = { saveCsv.launchOr(viewModel.fileName("csv"), viewModel::noFileApp) },
            onConfirm = viewModel::confirmRestore,
            onCancel = viewModel::cancelRestore,
            onMessageShown = viewModel::messageShown,
        ),
    )
}

private fun <I> ActivityResultLauncher<I>.launchOr(input: I, missing: () -> Unit) {
    try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
        missing()
    }
}
