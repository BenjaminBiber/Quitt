package io.github.benjaminbiber.quitt.feature.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.components.SectionLabel

/** Zustandslose Seite „Sicherung“, auch für Bilder und Tests. */
@Composable
fun BackupContent(state: BackupState, actions: BackupActions, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    Messages(snackbar, state.message, actions.onMessageShown)
    state.preview?.let { PreviewDialog(it, actions) }
    PageScaffold(
        title = stringResource(R.string.backup_title),
        onBack = actions.onBack,
        modifier = modifier,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                SectionLabel(stringResource(R.string.backup_save_section))
                Section(
                    texts = listOf(
                        stringResource(R.string.backup_save_text),
                        stringResource(R.string.backup_save_warning),
                    ),
                    button = stringResource(R.string.backup_save),
                    style = QuittButtonStyle.Primary,
                    enabled = !state.busy,
                    onClick = actions.onSave,
                )
                SectionLabel(stringResource(R.string.backup_restore_section))
                Section(
                    texts = listOf(stringResource(R.string.backup_restore_text)),
                    button = stringResource(R.string.backup_restore),
                    enabled = !state.busy,
                    onClick = actions.onRestore,
                )
                SectionLabel(stringResource(R.string.backup_csv_section))
                Section(
                    texts = listOf(stringResource(R.string.backup_csv_text)),
                    button = stringResource(R.string.backup_csv),
                    enabled = !state.busy,
                    onClick = actions.onCsv,
                )
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}

@Composable
private fun Section(
    texts: List<String>,
    button: String,
    enabled: Boolean,
    onClick: () -> Unit,
    style: QuittButtonStyle = QuittButtonStyle.Secondary,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        texts.forEach { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        QuittButton(
            text = button,
            onClick = onClick,
            style = style,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PreviewDialog(preview: BackupPreview, actions: BackupActions) {
    val persons = pluralStringResource(R.plurals.backup_preview_persons, preview.persons, preview.persons)
    val entries = pluralStringResource(R.plurals.backup_preview_entries, preview.entries, preview.entries)
    AlertDialog(
        onDismissRequest = actions.onCancel,
        title = { Text(stringResource(R.string.backup_preview_title)) },
        text = { Text(stringResource(R.string.backup_preview_text, persons, entries, preview.date)) },
        confirmButton = {
            TextButton(onClick = actions.onConfirm) { Text(stringResource(R.string.backup_preview_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onCancel) { Text(stringResource(R.string.backup_preview_cancel)) }
        },
    )
}

@Composable
private fun Messages(snackbar: SnackbarHostState, message: BackupMessage?, onShown: () -> Unit) {
    val text = message?.let { stringResource(it.text) }
    LaunchedEffect(message) {
        if (message == null || text == null) return@LaunchedEffect
        snackbar.showSnackbar(
            message = text,
            withDismissAction = message.isError,
            duration = if (message.isError) SnackbarDuration.Indefinite else SnackbarDuration.Long,
        )
        onShown()
    }
}
