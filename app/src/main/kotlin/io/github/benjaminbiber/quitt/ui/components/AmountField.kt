package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R

/** Kleines Feld für einen Betrag in einer Zeile. [description] sagt TalkBack, wessen Betrag es ist. */
@Composable
fun AmountField(
    digits: String,
    onText: (String) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    isError: Boolean = false,
) {
    val style = MaterialTheme.typography.titleMedium
    // Wächst mit der Schriftgröße, damit „999999,99 €“ hineinpasst.
    val width = with(LocalDensity.current) { (style.fontSize * FIELD_WIDTH_EM).toDp() } + 32.dp
    OutlinedTextField(
        value = digits,
        onValueChange = onText,
        modifier = modifier.width(width).semantics { contentDescription = description },
        textStyle = style.copy(textAlign = TextAlign.End),
        placeholder = {
            Text(placeholder, style = style, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
        },
        suffix = { Text(stringResource(R.string.entry_currency), modifier = Modifier.padding(start = 4.dp)) },
        isError = isError,
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        colors = quittFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    )
}

private const val FIELD_WIDTH_EM = 6.5f
