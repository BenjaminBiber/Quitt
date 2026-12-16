package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors

private const val MAX_TITLE = 80

/**
 * Textfeld für den Titel der Buchung, holt sich beim Erscheinen den Fokus. [onDone], sobald es ihn verliert, „Fertig“
 * gedrückt oder die Tastatur geschlossen wird; dann kommt der Ziffernblock zurück.
 */
@Composable
internal fun TitleField(title: String, onTitle: (String) -> Unit, onDone: () -> Unit) {
    val requester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var hadFocus by remember { mutableStateOf(false) }
    var hadKeyboard by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { requester.requestFocus() }
    LaunchedEffect(keyboardOpen) {
        if (keyboardOpen) {
            hadKeyboard = true
        } else if (hadKeyboard) {
            onDone()
        }
    }
    OutlinedTextField(
        value = title,
        onValueChange = { onTitle(it.take(MAX_TITLE)) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .focusRequester(requester)
            .onFocusChanged {
                if (it.isFocused) {
                    hadFocus = true
                } else if (hadFocus) {
                    onDone()
                }
            },
        label = { Text(stringResource(R.string.entry_name)) },
        placeholder = { Text(stringResource(R.string.entry_name_hint)) },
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
