package io.github.benjaminbiber.quitt.feature.standing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

private const val MAX_TITLE = 80

/** Titel des Auftrags; leer bleibt die Kategorie der Titel. */
@Composable
internal fun OrderTitleField(title: String, onTitle: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = title,
        onValueChange = { onTitle(it.take(MAX_TITLE)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        label = { Text(stringResource(R.string.standing_editor_title_label)) },
        placeholder = { Text(stringResource(R.string.standing_editor_title_hint)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = quittFieldColors(),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
    )
}

/** „Automatisch buchen“ oder „Vorher fragen“, je mit einem erklärenden Satz. */
@Composable
internal fun ModeChoice(mode: BookingMode, onMode: (BookingMode) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup()) {
        ModeOption(
            selected = mode == BookingMode.AUTOMATIC,
            title = R.string.standing_editor_mode_automatic,
            text = R.string.standing_editor_mode_automatic_text,
            onClick = { onMode(BookingMode.AUTOMATIC) },
        )
        ModeOption(
            selected = mode == BookingMode.ASK,
            title = R.string.standing_editor_mode_ask,
            text = R.string.standing_editor_mode_ask_text,
            onClick = { onMode(BookingMode.ASK) },
        )
    }
}

@Composable
private fun ModeOption(selected: Boolean, title: Int, text: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            modifier = Modifier.padding(horizontal = 8.dp),
            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.balanceColors.incomingText),
        )
        Column(Modifier.padding(start = 8.dp, end = 8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
