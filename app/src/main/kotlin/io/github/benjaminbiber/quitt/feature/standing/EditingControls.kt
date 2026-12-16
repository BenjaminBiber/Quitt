package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle

/** „Pausieren“ bzw. „Fortsetzen“ und „Löschen“ nebeneinander. */
@Composable
internal fun EditingButtons(paused: Boolean, enabled: Boolean, onPauseToggle: () -> Unit, onDelete: () -> Unit) {
    val pause = @Composable { modifier: Modifier ->
        QuittButton(
            text = stringResource(if (paused) R.string.standing_editor_resume else R.string.standing_editor_pause),
            onClick = onPauseToggle,
            modifier = modifier,
            icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            style = QuittButtonStyle.Secondary,
            enabled = enabled,
        )
    }
    val delete = @Composable { modifier: Modifier ->
        QuittButton(
            text = stringResource(R.string.standing_editor_delete),
            onClick = onDelete,
            modifier = modifier,
            icon = Icons.Rounded.DeleteOutline,
            style = QuittButtonStyle.Secondary,
            enabled = enabled,
        )
    }
    if (LocalDensity.current.fontScale >= STACKED_FONT_SCALE) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            pause(Modifier.fillMaxWidth())
            delete(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pause(Modifier.weight(1f))
            delete(Modifier.weight(1f))
        }
    }
}

/** „Dauerauftrag löschen?“ – schon gebuchte Einträge bleiben erhalten. */
@Composable
internal fun DeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.standing_editor_delete_title)) },
        text = { Text(stringResource(R.string.standing_editor_delete_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.standing_editor_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.standing_editor_delete_cancel)) }
        },
    )
}
