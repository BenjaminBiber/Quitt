package io.github.benjaminbiber.quitt.lock

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R

/** Meldet einmal, dass die App-Sperre mit der Gerätesperre weggefallen ist. */
@Composable
fun DeviceLockMissingDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_lock_missing_title)) },
        text = { Text(stringResource(R.string.settings_lock_missing_text)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_lock_missing_confirm)) }
        },
    )
}
