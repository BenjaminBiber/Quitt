package io.github.benjaminbiber.quitt.feature.person

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.DialogButton
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors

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
                shape = MaterialTheme.shapes.medium,
                colors = quittFieldColors(),
            )
        },
        confirmButton = {
            DialogButton(stringResource(R.string.person_save), { onConfirm(text) }, enabled = text.isNotBlank())
        },
        dismissButton = { DialogButton(stringResource(R.string.person_cancel), onDismiss) },
    )
}

/**
 * „Lena und 12 Buchungen werden gelöscht. Das lässt sich nicht rückgängig machen.“ Ist etwas ausgeliehen, steht auch
 * das da.
 */
@Composable
internal fun DeletePersonDialog(
    name: String,
    entryCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    loanCount: Int = 0,
) {
    val first = firstName(name)
    val entries = pluralStringResource(R.plurals.person_delete_text, entryCount, entryCount, first)
    val loans = if (loanCount > 0) pluralStringResource(R.plurals.person_delete_loans, loanCount, loanCount) else null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.person_delete_title, first)) },
        text = { Text(listOfNotNull(entries, loans).joinToString(" ")) },
        confirmButton = { DialogButton(stringResource(R.string.person_delete), onConfirm) },
        dismissButton = { DialogButton(stringResource(R.string.person_cancel), onDismiss) },
    )
}
