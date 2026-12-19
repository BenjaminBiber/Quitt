package io.github.benjaminbiber.quitt.feature.loan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.ui.components.DialogButton
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.format.loanTitle

/**
 * Beim Ändern: offen „Ist zurück“, zurückgegeben der Tag der Rückgabe und „Doch nicht zurück“; dazu „Löschen“ mit
 * Rückfrage. Beide übernehmen auch, was gerade geändert wurde.
 */
@Composable
internal fun LoanEditingSection(state: LoanEditorState, actions: LoanEditorActions) {
    var askDelete by rememberSaveable { mutableStateOf(false) }
    val returnedOn = state.loan?.returnedOn
    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (returnedOn != null) {
            Text(
                text = stringResource(R.string.loan_returned_on, longDate(returnedOn, state.today)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val toggle = @Composable { modifier: Modifier ->
            QuittButton(
                text = stringResource(if (state.returned) R.string.loan_mark_open else R.string.loan_mark_returned),
                onClick = if (state.returned) actions.onMarkOpen else actions.onMarkReturned,
                modifier = modifier,
                icon = if (state.returned) Icons.Rounded.Inventory2 else Icons.Rounded.Check,
                style = QuittButtonStyle.Secondary,
                enabled = state.canSave,
            )
        }
        val delete = @Composable { modifier: Modifier ->
            QuittButton(
                text = stringResource(R.string.loan_delete),
                onClick = { askDelete = true },
                modifier = modifier,
                icon = Icons.Rounded.DeleteOutline,
                style = QuittButtonStyle.Secondary,
                enabled = state.status == LoanEditorStatus.READY,
            )
        }
        if (isLargeFont()) {
            toggle(Modifier.fillMaxWidth())
            delete(Modifier.fillMaxWidth())
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                toggle(Modifier.weight(1f))
                delete(Modifier.weight(1f))
            }
        }
    }
    if (askDelete) {
        val title = state.loan?.let { loanTitle(it) }.orEmpty()
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text(stringResource(R.string.loan_delete_title, title)) },
            text = { Text(stringResource(R.string.loan_delete_text)) },
            confirmButton = {
                DialogButton(
                    text = stringResource(R.string.loan_delete_confirm),
                    onClick = {
                        askDelete = false
                        actions.onDelete()
                    },
                )
            },
            dismissButton = {
                DialogButton(stringResource(R.string.loan_delete_cancel), onClick = { askDelete = false })
            },
        )
    }
}
