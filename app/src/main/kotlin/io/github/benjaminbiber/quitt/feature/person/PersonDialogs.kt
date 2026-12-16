package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R

/** Dialog „Name ändern“ mit dem bisherigen Namen vorbelegt. */
@Composable
internal fun RenameDialog(name: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.person_rename)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.person_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.person_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.person_cancel)) } },
    )
}

/** „Lena und 12 Buchungen werden gelöscht. Das lässt sich nicht rückgängig machen.“ */
@Composable
internal fun DeletePersonDialog(name: String, entryCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val first = firstName(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.person_delete_title, first)) },
        text = { Text(pluralStringResource(R.plurals.person_delete_text, entryCount, entryCount, first)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.person_delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.person_cancel)) } },
    )
}
