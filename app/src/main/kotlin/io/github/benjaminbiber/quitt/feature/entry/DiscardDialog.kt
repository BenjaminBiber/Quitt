package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.DialogButton

/** „Eingabe verwerfen?“ beim Verlassen mit ungespeicherten Eingaben. */
@Composable
internal fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.entry_discard_title)) },
        text = { Text(stringResource(R.string.entry_discard_text)) },
        confirmButton = { DialogButton(stringResource(R.string.entry_discard_confirm), onDiscard) },
        dismissButton = { DialogButton(stringResource(R.string.entry_discard_keep), onKeep) },
    )
}
