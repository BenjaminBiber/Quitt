package io.github.benjaminbiber.quitt.lock

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.DialogButton

/** Meldet einmal, dass die App-Sperre mit der Gerätesperre weggefallen ist. */
@Composable
fun DeviceLockMissingDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_lock_missing_title)) },
        text = { Text(stringResource(R.string.settings_lock_missing_text)) },
        confirmButton = { DialogButton(stringResource(R.string.settings_lock_missing_confirm), onDismiss) },
    )
}
