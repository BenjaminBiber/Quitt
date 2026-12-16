package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R

/** „Eingabe verwerfen?“ beim Verlassen mit ungespeicherten Eingaben. */
@Composable
internal fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.entry_discard_title)) },
        text = { Text(stringResource(R.string.entry_discard_text)) },
        confirmButton = {
            TextButton(onClick = onDiscard) { Text(stringResource(R.string.entry_discard_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onKeep) { Text(stringResource(R.string.entry_discard_keep)) }
        },
    )
}
