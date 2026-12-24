package io.github.benjaminbiber.quitt.feature.entry

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.core.money.AmountKey
import io.github.benjaminbiber.quitt.ui.components.AmountKeypad

/**
 * Hochkant scrollt [form], Ziffernblock und [button] bleiben stehen. Quer reicht die Höhe dafür nicht, dann steht der
 * Ziffernblock rechts daneben. Ohne [showKeypad] entfällt er, etwa mit der Tastatur von Android.
 */
@Composable
internal fun KeypadLayout(
    showKeypad: Boolean,
    onKey: (AmountKey) -> Unit,
    form: @Composable (Modifier) -> Unit,
    button: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight && maxWidth >= WideMinWidth) {
            Row(Modifier.fillMaxSize().imePadding()) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    form(Modifier.weight(1f))
                    button()
                }
                if (showKeypad) {
                    AmountKeypad(
                        onKey = onKey,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(end = 20.dp, bottom = 20.dp),
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize().imePadding()) {
                Column(Modifier.weight(1f)) {
                    form(Modifier.weight(1f, fill = false))
                    if (showKeypad) AmountKeypad(onKey, Modifier.padding(horizontal = 20.dp))
                }
                button()
            }
        }
    }
}

private val WideMinWidth = 560.dp
