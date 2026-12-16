package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.AmountInput
import kotlinx.coroutines.flow.first

/**
 * Holt die Zifferntastatur von Android, sobald es erscheint. Das Feld liegt durchsichtig über der großen
 * Anzeige des Betrags: Die bleibt, wie sie ist, und Antippen öffnet die Tastatur wieder. Getippt wird immer
 * am Ende, nach denselben Regeln wie beim [AmountKeypad].
 *
 * [initial] gilt beim Erscheinen, danach führt das Feld und meldet jede Änderung an [onAmount].
 */
@Composable
fun AmountKeyboard(initial: AmountInput, onAmount: (AmountInput) -> Unit, modifier: Modifier = Modifier) {
    val state = remember { TextFieldState(initial.digits) }
    val requester = remember { FocusRequester() }
    val window = LocalWindowInfo.current
    val report by rememberUpdatedState(onAmount)
    val description = stringResource(R.string.components_amount_field)
    LaunchedEffect(Unit) {
        // In einem Blatt ist das Fenster erst kurz nach dem Inhalt bereit; vorher bliebe die Tastatur zu.
        snapshotFlow { window.isWindowFocused }.first { it }
        requester.requestFocus()
    }
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.collect { report(AmountInput.typed(it)) } }
    CompositionLocalProvider(LocalTextSelectionColors provides HiddenSelection) {
        BasicTextField(
            state = state,
            modifier = modifier
                .focusRequester(requester)
                .semantics { contentDescription = description },
            inputTransformation = AmountRules,
            // Nicht über `alpha`: Durchsichtige Elemente übergeht TalkBack.
            textStyle = TextStyle(color = Color.Transparent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(Color.Transparent),
        )
    }
}

/** Aus „16.5“ wird „16,5“, überzählige Stellen fallen weg; der Cursor bleibt am Ende. */
private val AmountRules = InputTransformation {
    val digits = AmountInput.typed(asCharSequence().toString()).digits
    if (!asCharSequence().contentEquals(digits)) replace(0, length, digits)
    placeCursorAtEnd()
}

private val HiddenSelection = TextSelectionColors(handleColor = Color.Transparent, backgroundColor = Color.Transparent)
